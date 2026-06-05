package com.brovko.booking.service;

import com.brovko.booking.dto.BookingRequest;
import com.brovko.booking.dto.BookingResponse;
import com.brovko.booking.dto.TimeSlot;
import com.brovko.booking.event.BookingEvent;
import com.brovko.booking.exception.BookingConflictException;
import com.brovko.booking.exception.BookingNotFoundException;
import com.brovko.booking.exception.RoomNotFoundException;
import com.brovko.booking.model.Booking;
import com.brovko.booking.model.Room;
import com.brovko.booking.repository.BookingRepository;
import com.brovko.booking.repository.RoomRepository;
import org.hibernate.exception.LockAcquisitionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private static final int SLOT_DURATION_MINUTES = 30;
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 100;

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final RabbitTemplate rabbitTemplate;
    private final SseService sseService;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository,
                          RabbitTemplate rabbitTemplate,
                          SseService sseService) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.sseService = sseService;
    }

    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        int retries = 0;
        while (true) {
            try {
                return createBookingInternal(request);
            } catch (DataAccessException | LockAcquisitionException e) {
                if (isDeadlockException(e)) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        logger.error("Превышено максимальное количество попыток при создании бронирования", e);
                        throw new BookingConflictException("Конфликт бронирований, попробуйте позже");
                    }
                    logger.warn("Deadlock при создании бронирования, повторная попытка {}/{}", retries, MAX_RETRIES);
                    try {
                        Thread.sleep(RETRY_DELAY_MS * retries);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new BookingConflictException("Прервано");
                    }
                } else {
                    throw e;
                }
            }
        }
    }

    private BookingResponse createBookingInternal(BookingRequest request) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            logger.warn("Пользователь не авторизован");
            throw new BookingConflictException("User not authenticated");
        }

        logger.info("Пользователь {} создаёт бронирование для комнаты {} с {} по {}", 
            userId, request.roomId(), request.startTime(), request.endTime());

        var conflictingBookings = bookingRepository.findConflictingBookings(
                request.roomId(), request.startTime(), request.endTime());

        if (!conflictingBookings.isEmpty()) {
            Booking existing = conflictingBookings.get(0);
            throw new BookingConflictException(
                String.format("Time slot is already booked from %s to %s",
                    existing.getStartTime(), existing.getEndTime()));
        }

        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new RoomNotFoundException("Room not found with id: " + request.roomId()));

        Booking booking = new Booking(room, userId, request.startTime(), request.endTime());
        booking = bookingRepository.save(booking);

        BookingEvent event = BookingEvent.created(booking);
        rabbitTemplate.convertAndSend(
                com.brovko.booking.config.RabbitMQConfig.EXCHANGE_NAME,
                com.brovko.booking.config.RabbitMQConfig.ROUTING_KEY,
                event
        );

        sseService.sendToRoom(room.getId(), event);

        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse moveBooking(Long bookingId, LocalDateTime newStartTime, LocalDateTime newEndTime) {
        int retries = 0;
        while (true) {
            try {
                return moveBookingInternal(bookingId, newStartTime, newEndTime);
            } catch (DataAccessException | LockAcquisitionException e) {
                if (isDeadlockException(e)) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        logger.error("Превышено максимальное количество попыток при перемещении бронирования", e);
                        throw new BookingConflictException("Конфликт бронирований, попробуйте позже");
                    }
                    logger.warn("Deadlock при перемещении бронирования, повторная попытка {}/{}", retries, MAX_RETRIES);
                    try {
                        Thread.sleep(RETRY_DELAY_MS * retries);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new BookingConflictException("Прервано");
                    }
                } else {
                    throw e;
                }
            }
        }
    }

    private BookingResponse moveBookingInternal(Long bookingId, LocalDateTime newStartTime, LocalDateTime newEndTime) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            logger.warn("Пользователь не авторизован");
            throw new BookingConflictException("User not authenticated");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUserId().equals(userId)) {
            logger.warn("Пользователь {} пытается перенести чужую бронь {}", userId, bookingId);
            throw new BookingConflictException("Cannot move another user's booking");
        }

        logger.info("Пользователь {} переносит бронирование {} на время {} - {}", 
            userId, bookingId, newStartTime, newEndTime);

        var conflictingBookings = bookingRepository.findConflictingBookings(
                booking.getRoom().getId(), newStartTime, newEndTime);

        conflictingBookings.removeIf(b -> b.getId().equals(bookingId));

        if (!conflictingBookings.isEmpty()) {
            Booking existing = conflictingBookings.get(0);
            throw new BookingConflictException(
                String.format("Time slot is already booked from %s to %s",
                    existing.getStartTime(), existing.getEndTime()));
        }

        booking.setStartTime(newStartTime);
        booking.setEndTime(newEndTime);
        booking = bookingRepository.save(booking);

        BookingEvent event = BookingEvent.moved(booking);
        rabbitTemplate.convertAndSend(
                com.brovko.booking.config.RabbitMQConfig.EXCHANGE_NAME,
                com.brovko.booking.config.RabbitMQConfig.ROUTING_KEY,
                event
        );

        sseService.sendToRoom(booking.getRoom().getId(), event);

        return BookingResponse.from(booking);
    }

    @Transactional
    public void cancelBooking(Long bookingId) {
        Long userId = getCurrentUserId();
        if (userId == null) {
            logger.warn("Пользователь не авторизован");
            throw new BookingConflictException("User not authenticated");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUserId().equals(userId)) {
            logger.warn("Пользователь {} пытается отменить чужую бронь {}", userId, bookingId);
            throw new BookingConflictException("Cannot cancel another user's booking");
        }

        logger.info("Пользователь {} отменяет бронирование {}", userId, bookingId);

        bookingRepository.delete(booking);

        BookingEvent event = BookingEvent.cancelled(booking);
        rabbitTemplate.convertAndSend(
                com.brovko.booking.config.RabbitMQConfig.EXCHANGE_NAME,
                com.brovko.booking.config.RabbitMQConfig.ROUTING_KEY,
                event
        );

        sseService.sendToRoom(booking.getRoom().getId(), event);
    }

    public List<BookingResponse> getRoomBookings(Long roomId) {
        return bookingRepository.findByRoomId(roomId).stream()
                .map(BookingResponse::from)
                .toList();
    }

    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll().stream()
                .map(BookingResponse::from)
                .toList();
    }

    public List<TimeSlot> getAvailableSlots(Long roomId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);

        List<TimeSlot> allSlots = generateTimeSlots(dayStart, dayEnd);

        List<Booking> bookings = bookingRepository.findByRoomId(roomId);

        return allSlots.stream()
                .map(slot -> {
                    boolean isAvailable = bookings.stream()
                            .noneMatch(booking -> slot.start().isBefore(booking.getEndTime())
                                    && slot.end().isAfter(booking.getStartTime()));
                    return new TimeSlot(slot.start(), slot.end(), isAvailable);
                })
                .toList();
    }

    private List<TimeSlot> generateTimeSlots(LocalDateTime start, LocalDateTime end) {
        List<TimeSlot> slots = new ArrayList<>();
        LocalDateTime current = start;

        while (current.plusMinutes(SLOT_DURATION_MINUTES).isBefore(end)) {
            slots.add(new TimeSlot(current, current.plusMinutes(SLOT_DURATION_MINUTES), true));
            current = current.plusMinutes(SLOT_DURATION_MINUTES);
        }

        return slots;
    }

    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter subscribeToRoom(Long roomId) {
        return sseService.subscribeToRoom(roomId);
    }

    private boolean isDeadlockException(Exception e) {
        if (e instanceof LockAcquisitionException) {
            return true;
        }
        if (e.getCause() != null) {
            String sqlState = getSqlState(e.getCause());
            return "40P01".equals(sqlState);
        }
        return false;
    }

    private String getSqlState(Throwable t) {
        String className = t.getClass().getName();
        if (className.contains("PSQLException")) {
            try {
                java.lang.reflect.Method method = t.getClass().getMethod("getSQLState");
                return (String) method.invoke(t);
            } catch (Exception ignored) {
            }
        }
        if (t instanceof org.hibernate.exception.JDBCConnectionException) {
            return ((org.hibernate.exception.JDBCConnectionException) t).getSQLState();
        }
        return null;
    }

    private Long getCurrentUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        
        var principal = authentication.getPrincipal();
        if (principal instanceof UserIdUserDetails userDetailsWithId) {
            return userDetailsWithId.getUserId();
        }
        return null;
    }
}
