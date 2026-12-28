package com.chess.backend;

import com.chess.backend.application.port.in.CreateRoomCommand;
import com.chess.backend.application.port.in.JoinRoomCommand;
import com.chess.backend.application.port.in.MakeMoveCommand;
import com.chess.backend.application.service.RoomService;
import com.chess.backend.domain.BasicMoveValidator;
import com.chess.backend.domain.DomainException;
import com.chess.backend.domain.Move;
import com.chess.backend.domain.PieceColor;
import com.chess.backend.domain.Room;
import com.chess.backend.domain.RoomStatus;
import com.chess.backend.infrastructure.adapter.out.FileRoomRepositoryAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RoomServiceTest {

    @Test
    void createsJoinsAndPlaysValidMovesWithInMemoryAdapter() {
        RoomService service = new RoomService(new InMemoryRoomRepositoryAdapter(), new BasicMoveValidator());

        Room created = service.createRoom(new CreateRoomCommand("Alice"));
        assertEquals(RoomStatus.WAITING, created.status());

        Room joined = service.joinRoom(new JoinRoomCommand(created.code(), "Bob"));
        assertEquals(RoomStatus.IN_PROGRESS, joined.status());

        service.makeMove(new MakeMoveCommand(created.code(), "Alice", "e2", "e4"));
        Room updated = service.makeMove(new MakeMoveCommand(created.code(), "Bob", "e7", "e5"));

        assertEquals(PieceColor.WHITE, updated.turn());
        List<Move> iterated = new ArrayList<>();
        for (Move move : updated.history()) {
            iterated.add(move);
        }
        assertEquals(2, iterated.size());
        assertEquals("e2", iterated.get(0).from());
        assertEquals("e4", iterated.get(0).to());
    }

    @Test
    void rejectsInvalidMoveAndMissingRoom() {
        RoomService service = new RoomService(new InMemoryRoomRepositoryAdapter(), new BasicMoveValidator());
        Room created = service.createRoom(new CreateRoomCommand("Alice"));
        service.joinRoom(new JoinRoomCommand(created.code(), "Bob"));

        DomainException invalidMove = assertThrows(
                DomainException.class,
                () -> service.makeMove(new MakeMoveCommand(created.code(), "Alice", "e2", "e5"))
        );
        assertEquals("INVALID_MOVE", invalidMove.code());

        DomainException wrongTurn = assertThrows(
                DomainException.class,
                () -> service.makeMove(new MakeMoveCommand(created.code(), "Bob", "e7", "e5"))
        );
        assertEquals("CONFLICT", wrongTurn.code());

        DomainException missing = assertThrows(
                DomainException.class,
                () -> service.getRoom("XXXXXX")
        );
        assertEquals("NOT_FOUND", missing.code());
    }

    @Test
    void persistsRoomsAcrossRepositoryRestart(@TempDir Path tempDir) {
        Path store = tempDir.resolve("games.jsonl");
        RoomService writer = new RoomService(new FileRoomRepositoryAdapter(store), new BasicMoveValidator());
        Room created = writer.createRoom(new CreateRoomCommand("Alice"));
        writer.joinRoom(new JoinRoomCommand(created.code(), "Bob"));
        writer.makeMove(new MakeMoveCommand(created.code(), "Alice", "d2", "d4"));

        RoomService reader = new RoomService(new FileRoomRepositoryAdapter(store), new BasicMoveValidator());
        Room reloaded = reader.getRoom(created.code());

        assertEquals(RoomStatus.IN_PROGRESS, reloaded.status());
        assertEquals(1, reloaded.history().size());
        assertTrue(reloaded.boardNotation().contains("3P4"));
    }
}