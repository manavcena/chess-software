package com.chess.backend.application.service;

import com.chess.backend.application.port.in.CreateRoomCommand;
import com.chess.backend.application.port.in.JoinRoomCommand;
import com.chess.backend.application.port.in.MakeMoveCommand;
import com.chess.backend.application.port.in.RoomCommandPort;
import com.chess.backend.application.port.in.RoomQueryPort;
import com.chess.backend.application.port.out.RoomRepositoryPort;
import com.chess.backend.domain.DomainException;
import com.chess.backend.domain.MoveValidator;
import com.chess.backend.domain.Room;
import com.chess.backend.domain.Square;

import java.util.Comparator;
import java.util.List;

public final class RoomService implements RoomCommandPort, RoomQueryPort {

    private final RoomRepositoryPort repository;
    private final MoveValidator moveValidator;

    public RoomService(RoomRepositoryPort repository, MoveValidator moveValidator) {
        this.repository = repository;
        this.moveValidator = moveValidator;
    }

    @Override
    public synchronized Room createRoom(CreateRoomCommand command) {
        Room room = Room.create(command.playerName());
        while (repository.findByCode(room.code()).isPresent()) {
            room = Room.create(command.playerName());
        }
        repository.save(room);
        return room;
    }

    @Override
    public synchronized Room joinRoom(JoinRoomCommand command) {
        Room room = requireRoom(command.roomCode());
        Room updated = room.join(command.playerName());
        repository.save(updated);
        return updated;
    }

    @Override
    public synchronized Room makeMove(MakeMoveCommand command) {
        Room room = requireRoom(command.roomCode());
        Square from = Square.of(command.from());
        Square to = Square.of(command.to());
        Room updated = room.playMove(command.playerName(), from, to, moveValidator);
        repository.save(updated);
        return updated;
    }

    @Override
    public synchronized Room getRoom(String roomCode) {
        return requireRoom(roomCode);
    }

    @Override
    public synchronized List<Room> listRooms() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(Room::createdAt).reversed())
                .toList();
    }

    private Room requireRoom(String rawCode) {
        if (rawCode == null || rawCode.trim().isEmpty()) {
            throw new DomainException("BAD_REQUEST", "Room code is required");
        }
        String normalized = rawCode.trim().toUpperCase();
        return repository.findByCode(normalized)
                .orElseThrow(() -> new DomainException("NOT_FOUND", "Room not found: " + normalized));
    }
}