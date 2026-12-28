package com.chess.frontend;

import com.chess.frontend.application.port.out.ChessServicePort;
import com.chess.frontend.domain.MoveRecord;
import com.chess.frontend.domain.RoomSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FakeChessServiceAdapter implements ChessServicePort {

    private final Map<String, RoomSnapshot> rooms = new LinkedHashMap<>();

    @Override
    public RoomSnapshot createRoom(String playerName) {
        RoomSnapshot room = new RoomSnapshot(
                "ABC123",
                "WAITING",
                playerName,
                "",
                "WHITE",
                "",
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR",
                "2026-12-27T15:00:00Z",
                List.of()
        );
        rooms.put(room.code(), room);
        return room;
    }

    @Override
    public RoomSnapshot joinRoom(String roomCode, String playerName) {
        RoomSnapshot existing = getRoom(roomCode);
        RoomSnapshot updated = new RoomSnapshot(
                existing.code(),
                "IN_PROGRESS",
                existing.whitePlayer(),
                playerName,
                "WHITE",
                "",
                existing.board(),
                existing.createdAt(),
                existing.moves()
        );
        rooms.put(updated.code(), updated);
        return updated;
    }

    @Override
    public RoomSnapshot makeMove(String roomCode, String playerName, String from, String to) {
        RoomSnapshot existing = getRoom(roomCode);
        List<MoveRecord> moves = new ArrayList<>(existing.moves());
        moves.add(new MoveRecord(moves.size() + 1, playerName, existing.turn(), from, to, "PAWN", "", "2026-12-27T15:01:00Z"));
        String nextTurn = "WHITE".equals(existing.turn()) ? "BLACK" : "WHITE";
        RoomSnapshot updated = new RoomSnapshot(
                existing.code(),
                "IN_PROGRESS",
                existing.whitePlayer(),
                existing.blackPlayer(),
                nextTurn,
                "",
                "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR",
                existing.createdAt(),
                moves
        );
        rooms.put(updated.code(), updated);
        return updated;
    }

    @Override
    public RoomSnapshot getRoom(String roomCode) {
        RoomSnapshot room = rooms.get(roomCode);
        if (room == null) {
            throw new IllegalStateException("Room not found: " + roomCode);
        }
        return room;
    }

    @Override
    public List<RoomSnapshot> listRooms() {
        return new ArrayList<>(rooms.values());
    }
}