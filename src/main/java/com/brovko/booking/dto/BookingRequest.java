package com.brovko.booking.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Запрос на создание бронирования")
public record BookingRequest(
    @Schema(description = "ID комнаты", example = "1", required = true)
    Long roomId,
    
    @Schema(description = "Время начала", example = "2025-01-15T14:00:00", required = true)
    LocalDateTime startTime,
    
    @Schema(description = "Время окончания", example = "2025-01-15T15:00:00", required = true)
    LocalDateTime endTime
) {}
