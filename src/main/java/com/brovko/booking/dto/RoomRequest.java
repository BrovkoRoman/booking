package com.brovko.booking.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Запрос на создание комнаты")
public record RoomRequest(
    @Schema(description = "Название комнаты", example = "Переговорная A", required = true)
    String name,
    
    @Schema(description = "Вместимость комнаты", example = "10", required = true)
    Integer capacity
) {}
