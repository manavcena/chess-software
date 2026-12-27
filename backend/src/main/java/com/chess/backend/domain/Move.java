package com.chess.backend.domain;

import java.time.Instant;

public record Move(
        int number,
        String player,
        PieceColor color,
        String from,
        String to,
        PieceType piece,
        String captured,
        String playedAt
) {
    public static Move of(
            int number,
            String player,
            PieceColor color,
            Square from,
            Square to,
            Piece moved,
            Piece capturedPiece
    ) {
        return new Move(
                number,
                player,
                color,
                from.toNotation(),
                to.toNotation(),
                moved.type(),
                capturedPiece == null ? "" : capturedPiece.type().name(),
                Instant.now().toString()
        );
    }
}