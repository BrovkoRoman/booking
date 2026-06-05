package com.brovko.booking.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;

@Schema(description = "Переговорная комната")
@Entity
@Table(name = "rooms")
public class Room {
    @Schema(description = "Уникальный идентификатор комнаты", example = "1")
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Название комнаты", example = "Переговорная A")
    @Column(nullable = false)
    private String name;

    @Schema(description = "Вместимость комнаты", example = "10")
    private Integer capacity;

    public Room() {}

    public Room(String name, Integer capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
}

