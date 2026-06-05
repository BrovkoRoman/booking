package com.brovko.booking.controller;

import com.brovko.booking.dto.BookingRequest;
import com.brovko.booking.dto.BookingResponse;
import com.brovko.booking.dto.TimeSlot;
import com.brovko.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Бронирования", description = "API для управления бронированиями")
@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private static final Logger logger = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Operation(summary = "Создать бронирование", description = "Создаёт новое бронирование переговорной комнаты")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Бронирование успешно создано"),
        @ApiResponse(responseCode = "400", description = "Некорректный запрос"),
        @ApiResponse(responseCode = "409", description = "Временной слот уже занят")
    })
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@RequestBody BookingRequest request) {
        logger.info("Получен запрос на создание бронирования");
        BookingResponse response = bookingService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Перенести бронирование", description = "Изменяет время существующего бронирования")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Бронирование успешно перенесено"),
        @ApiResponse(responseCode = "404", description = "Бронирование не найдено"),
        @ApiResponse(responseCode = "409", description = "Новый временной слот уже занят")
    })
    @PutMapping("/{bookingId}/move")
    public ResponseEntity<BookingResponse> moveBooking(
            @PathVariable Long bookingId,
            @RequestBody MoveRequest request) {
        logger.info("Получен запрос на перенос бронирования: {}", bookingId);
        BookingResponse response = bookingService.moveBooking(
                bookingId, request.startTime(), request.endTime());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Получить все бронирования", description = "Возвращает список всех бронирований в системе")
    @GetMapping
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        List<BookingResponse> bookings = bookingService.getAllBookings();
        return ResponseEntity.ok(bookings);
    }

    @Operation(summary = "Получить бронирования комнаты", description = "Возвращает все бронирования для конкретной комнаты")
    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<BookingResponse>> getRoomBookings(@PathVariable Long roomId) {
        List<BookingResponse> bookings = bookingService.getRoomBookings(roomId);
        return ResponseEntity.ok(bookings);
    }

    @Operation(summary = "Отменить бронирование", description = "Отменяет существующее бронирование")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Бронирование успешно отменено"),
        @ApiResponse(responseCode = "404", description = "Бронирование не найдено")
    })
    @DeleteMapping("/{bookingId}")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long bookingId) {
        bookingService.cancelBooking(bookingId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Получить доступные слоты", description = "Возвращает список доступных временных слотов для комнаты на указанную дату")
    @GetMapping("/room/{roomId}/slots")
    public ResponseEntity<List<TimeSlot>> getAvailableSlots(
            @PathVariable Long roomId,
            @RequestParam LocalDate date) {
        List<TimeSlot> slots = bookingService.getAvailableSlots(roomId, date);
        return ResponseEntity.ok(slots);
    }

    @Operation(summary = "SSE поток событий комнаты", description = "Server-Sent Events для получения уведомлений об изменениях в комнате в реальном времени")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Подписка установлена"),
        @ApiResponse(responseCode = "400", description = "Некорректный roomId")
    })
    @GetMapping("/stream")
    public SseEmitter streamEvents(@RequestParam Long roomId) {
        return bookingService.subscribeToRoom(roomId);
    }

    public record MoveRequest(java.time.LocalDateTime startTime, java.time.LocalDateTime endTime) {}
}
