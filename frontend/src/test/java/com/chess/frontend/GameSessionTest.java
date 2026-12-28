package com.chess.frontend;

import com.chess.frontend.application.service.GameSession;
import com.chess.frontend.domain.RoomSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class GameSessionTest {

    @Test
    void notifiesObserverAndSupportsReplayWithoutHttp() {
        GameSession session = new GameSession(new FakeChessServiceAdapter());
        List<String> boards = new ArrayList<>();
        List<Boolean> replayFlags = new ArrayList<>();

        session.addObserver((room, rooms, displayBoard, replayStep, replaying, player, from, to, msg, err) -> {
            boards.add(displayBoard);
            replayFlags.add(replaying);
        });

        session.createRoom("Alice");
        session.joinRoom("ABC123", "Bob");
        session.playMove("e2", "e4", "Alice");
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR", boards.get(boards.size() - 1));
        assertFalse(replayFlags.get(replayFlags.size() - 1));

        session.replayStart();
        assertEquals("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR", boards.get(boards.size() - 1));
        assertTrue(replayFlags.get(replayFlags.size() - 1));

        session.replayNext();
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR", boards.get(boards.size() - 1));
        assertFalse(replayFlags.get(replayFlags.size() - 1));

        RoomSnapshot fetched = session.fetchCurrentRoom();
        assertEquals(1, fetched.moves().size());
    }
}