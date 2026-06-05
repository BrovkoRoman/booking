package com.brovko.booking.controller;

import com.brovko.booking.dto.RoomRequest;
import com.brovko.booking.model.Room;
import com.brovko.booking.repository.BookingRepository;
import com.brovko.booking.repository.RoomRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Комнаты", description = "API для управления переговорными комнатами")
@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public RoomController(RoomRepository roomRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @Operation(summary = "Получить все комнаты", description = "Возвращает список всех переговорных комнат")
    @GetMapping
    public ResponseEntity<List<Room>> getAllRooms() {
        List<Room> rooms = roomRepository.findAll();
        return ResponseEntity.ok(rooms);
    }

    @Operation(summary = "Получить комнату по ID", description = "Возвращает информацию о конкретной комнате")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Комната найдена"),
        @ApiResponse(responseCode = "404", description = "Комната не найдена")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Room> getRoom(@PathVariable Long id) {
        return roomRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Создать комнату", description = "Создаёт новую переговорную комнату")
    @ApiResponse(responseCode = "200", description = "Комната успешно создана")
    @PostMapping
    public ResponseEntity<Room> createRoom(@RequestBody RoomRequest request) {
        Room room = new Room(request.name(), request.capacity());
        Room saved = roomRepository.save(room);
        return ResponseEntity.ok(saved);
    }

    @Operation(summary = "Удалить комнату", description = "Удаляет переговорную комнату по ID. Все бронирования этой комнаты также удаляются.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Комната успешно удалена"),
        @ApiResponse(responseCode = "404", description = "Комната не найдена")
    })
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        if (roomRepository.existsById(id)) {
            bookingRepository.deleteByRoomId(id);
            roomRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
