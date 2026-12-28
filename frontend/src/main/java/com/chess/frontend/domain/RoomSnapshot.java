package com.chess.frontend.domain;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public record RoomSnapshot(
        String code,
        String status,
        String whitePlayer,
        String blackPlayer,
        String turn,
        String winner,
        String board,
        String createdAt,
        List<MoveRecord> moves
) implements Iterable<MoveRecord> {

    public RoomSnapshot {
        moves = Collections.unmodifiableList(moves);
    }

    public String summary() {
        String opponent = blackPlayer.isEmpty() ? "waiting..." : blackPlayer;
        return code + " | " + status + " | " + whitePlayer + " vs " + opponent + " (" + moves.size() + " moves)";
    }

    @Override
    public Iterator<MoveRecord> iterator() {
        return moves.iterator();
    }
}