package com.brovko.booking.service;

import com.brovko.booking.event.BookingEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Service
public class SseService {
    private final Map<Long, Set<SseEmitter>> roomEmitters = new ConcurrentHashMap<>();

    public SseEmitter subscribeToRoom(Long roomId) {
        Set<SseEmitter> emitters = roomEmitters.computeIfAbsent(roomId, k -> new CopyOnWriteArraySet<>());
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);

        emitter.onCompletion(() -> {
            emitters.remove(emitter);
            cleanupRoomIfEmpty(roomId);
        });
        
        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            cleanupRoomIfEmpty(roomId);
        });

        return emitter;
    }

    public void sendToRoom(Long roomId, BookingEvent event) {
        Set<SseEmitter> emitters = roomEmitters.get(roomId);
        if (emitters != null) {
            emitters.removeIf(emitter -> {
                try {
                    emitter.send(SseEmitter.event()
                            .name("room_event")
                            .data(event));
                    return false;
                } catch (IOException e) {
                    return true;
                }
            });
            cleanupRoomIfEmpty(roomId);
        }
    }

    private void cleanupRoomIfEmpty(Long roomId) {
        Set<SseEmitter> emitters = roomEmitters.get(roomId);
        if (emitters == null || emitters.isEmpty()) {
            roomEmitters.remove(roomId);
        }
    }
}
