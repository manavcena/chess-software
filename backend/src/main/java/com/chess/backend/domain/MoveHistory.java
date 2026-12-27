package com.chess.backend.domain;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MoveHistory implements Iterable<Move> {

    private final List<Move> moves;

    private MoveHistory(List<Move> moves) {
        this.moves = List.copyOf(moves);
    }

    public static MoveHistory empty() {
        return new MoveHistory(List.of());
    }

    public static MoveHistory from(List<Move> existingMoves) {
        return new MoveHistory(existingMoves);
    }

    public MoveHistory append(Move move) {
        List<Move> updated = new ArrayList<>(moves);
        updated.add(move);
        return new MoveHistory(updated);
    }

    public int size() {
        return moves.size();
    }

    public List<Move> asList() {
        return moves;
    }

    @Override
    public Iterator<Move> iterator() {
        return moves.iterator();
    }
}