package com.chess.backend;

import com.chess.backend.application.port.out.RoomRepositoryPort;
import com.chess.backend.domain.Room;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryRoomRepositoryAdapter implements RoomRepositoryPort {

    private final Map<String, Room> storage = new LinkedHashMap<>();

    @Override
    public void save(Room room) {
        storage.put(room.code(), room);
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return Optional.ofNullable(storage.get(code));
    }

    @Override
    public List<Room> findAll() {
        return new ArrayList<>(storage.values());
    }
}