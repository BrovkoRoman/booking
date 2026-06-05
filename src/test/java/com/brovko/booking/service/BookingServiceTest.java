package com.brovko.booking.service;

import com.brovko.booking.dto.BookingRequest;
import com.brovko.booking.dto.BookingResponse;
import com.brovko.booking.exception.BookingConflictException;
import com.brovko.booking.exception.RoomNotFoundException;
import com.brovko.booking.model.Booking;
import com.brovko.booking.model.Room;
import com.brovko.booking.repository.BookingRepository;
import com.brovko.booking.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class BookingServiceTest {
    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private SseService sseService;

    @InjectMocks
    private BookingService bookingService;

    private Room testRoom;
    private final Long testUserId = 123L;
    private SecurityContext securityContext;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        testRoom = new Room("Test Room", 10);
        testRoom.setId(1L);
        
        securityContext = SecurityContextHolder.createEmptyContext();
        SecurityContextHolder.setContext(securityContext);
        
        doNothing().when(sseService).sendToRoom(anyLong(), any());
        
        doAnswer(invocation -> null).when(rabbitTemplate).convertAndSend(any(), any(), (Object) any());
    }

    private void setupAuthenticatedUser(Long userId) {
        var userDetails = new UserIdUserDetails(
            new org.springframework.security.core.userdetails.User(
                userId.toString(), "password", 
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
            ),
            userId
        );
        var authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
            userDetails, null, userDetails.getAuthorities()
        );
        securityContext.setAuthentication(authentication);
    }

    @Test
    void testCreateBooking_Success() {
        setupAuthenticatedUser(testUserId);
        
        BookingRequest request = new BookingRequest(1L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));

        when(roomRepository.findById(1L)).thenReturn(Optional.of(testRoom));
        when(bookingRepository.findConflictingBookings(anyLong(), any(), any())).thenReturn(List.of());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(1L);
            return booking;
        });

        BookingResponse response = bookingService.createBooking(request);

        assertNotNull(response);
        assertNotNull(response.id());
        assertEquals(1L, response.roomId());
    }

    @Test
    void testCreateBooking_RoomNotFound() {
        setupAuthenticatedUser(testUserId);
        
        BookingRequest request = new BookingRequest(999L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));

        when(roomRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RoomNotFoundException.class, () -> {
            bookingService.createBooking(request);
        });
    }

    @Test
    void testCreateBooking_TimeSlotConflict() {
        setupAuthenticatedUser(testUserId);
        
        BookingRequest request = new BookingRequest(1L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));

        Room room = new Room("Room", 10);
        room.setId(1L);

        Booking existingBooking = new Booking(room, 456L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));
        existingBooking.setId(1L);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(bookingRepository.findConflictingBookings(anyLong(), any(), any()))
            .thenReturn(List.of(existingBooking));

        assertThrows(BookingConflictException.class, () -> {
            bookingService.createBooking(request);
        });
    }

    @Test
    void testMoveBooking_Success() {
        setupAuthenticatedUser(testUserId);
        
        Long bookingId = 1L;
        LocalDateTime newStart = LocalDateTime.now().plusDays(2);
        LocalDateTime newEnd = newStart.plusHours(1);

        Room room = new Room("Room", 10);
        room.setId(1L);

        Booking booking = new Booking(room, testUserId,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));
        booking.setId(bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.findConflictingBookings(anyLong(), any(), any())).thenReturn(new ArrayList<>());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArguments()[0]);

        BookingResponse response = bookingService.moveBooking(bookingId, newStart, newEnd);

        assertNotNull(response);
        assertEquals(newStart, response.startTime());
        assertEquals(newEnd, response.endTime());
    }

    @Test
    void testMoveBooking_CannotMoveOtherUsersBooking() {
        setupAuthenticatedUser(testUserId);
        
        Long bookingId = 1L;
        LocalDateTime newStart = LocalDateTime.now().plusDays(2);
        LocalDateTime newEnd = newStart.plusHours(1);

        Room room = new Room("Room", 10);
        room.setId(1L);

        Booking booking = new Booking(room, 456L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));
        booking.setId(bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(BookingConflictException.class, () -> {
            bookingService.moveBooking(bookingId, newStart, newEnd);
        });
    }

    @Test
    void testCancelBooking_Success() {
        setupAuthenticatedUser(testUserId);
        
        Long bookingId = 1L;

        Room room = new Room("Room", 10);
        room.setId(1L);

        Booking booking = new Booking(room, testUserId,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));
        booking.setId(bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        bookingService.cancelBooking(bookingId);

        verify(bookingRepository).delete(booking);
    }

    @Test
    void testCancelBooking_CannotCancelOtherUsersBooking() {
        setupAuthenticatedUser(testUserId);
        
        Long bookingId = 1L;

        Room room = new Room("Room", 10);
        room.setId(1L);

        Booking booking = new Booking(room, 456L,
            LocalDateTime.now().plusDays(1),
            LocalDateTime.now().plusDays(1).plusHours(1));
        booking.setId(bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThrows(BookingConflictException.class, () -> {
            bookingService.cancelBooking(bookingId);
        });
    }
}
