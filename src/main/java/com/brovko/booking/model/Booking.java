package com.brovko.booking.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Schema(description = "Бронирование переговорной комнаты")
@Entity
@Table(name = "bookings")
public class Booking {
    @Schema(description = "Уникальный идентификатор бронирования", example = "1")
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Переговорная комната")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Schema(description = "ID пользователя", example = "123")
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Schema(description = "Время начала", example = "2025-01-15T14:00:00")
    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Schema(description = "Время окончания", example = "2025-01-15T15:00:00")
    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Schema(description = "Дата создания", example = "2025-01-15T10:00:00")
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Booking() {}

    public Booking(Room room, Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        this.room = room;
        this.userId = userId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isTimeSlotOverlapping(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return startTime.isBefore(otherEnd) && endTime.isAfter(otherStart);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

