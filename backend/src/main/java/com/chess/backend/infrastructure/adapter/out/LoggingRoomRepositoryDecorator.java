package com.chess.backend.infrastructure.adapter.out;

import com.chess.backend.application.port.out.RoomRepositoryPort;
import com.chess.backend.domain.Room;

import java.util.List;
import java.util.Optional;

public final class LoggingRoomRepositoryDecorator implements RoomRepositoryPort {

    private final RoomRepositoryPort delegate;

    public LoggingRoomRepositoryDecorator(RoomRepositoryPort delegate) {
        this.delegate = delegate;
    }

    @Override
    public void save(Room room) {
        System.out.println("[REPO] Saving room " + room.code() + " (" + room.status() + ", moves=" + room.history().size() + ")");
        delegate.save(room);
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return delegate.findByCode(code);
    }

    @Override
    public List<Room> findAll() {
        List<Room> rooms = delegate.findAll();
        System.out.println("[REPO] Loaded " + rooms.size() + " rooms");
        return rooms;
    }
}