package com.brovko.booking.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Временной слот")
public record TimeSlot(
    @Schema(description = "Начало слота", example = "2025-01-15T14:00:00")
    LocalDateTime start,
    
    @Schema(description = "Конец слота", example = "2025-01-15T14:30:00")
    LocalDateTime end,
    
    @Schema(description = "Доступен ли слот", example = "true")
    boolean available
) {}
