package com.brovko.booking.dto;

import com.brovko.booking.model.Booking;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Ответ с данными бронирования")
public record BookingResponse(
    @Schema(description = "ID бронирования", example = "1")
    Long id,
    
    @Schema(description = "ID комнаты", example = "1")
    Long roomId,
    
    @Schema(description = "Название комнаты", example = "Переговорная A")
    String roomName,
    
    @Schema(description = "ID пользователя", example = "123")
    Long userId,
    
    @Schema(description = "Время начала", example = "2025-01-15T14:00:00")
    LocalDateTime startTime,
    
    @Schema(description = "Время окончания", example = "2025-01-15T15:00:00")
    LocalDateTime endTime,
    
    @Schema(description = "Дата создания", example = "2025-01-15T10:00:00")
    LocalDateTime createdAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getRoom().getId(),
            booking.getRoom().getName(),
            booking.getUserId(),
            booking.getStartTime(),
            booking.getEndTime(),
            booking.getCreatedAt()
        );
    }
}
