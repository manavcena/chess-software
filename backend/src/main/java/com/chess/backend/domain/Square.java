package com.chess.backend.domain;

public record Square(int row, int col) {

    public static Square of(int row, int col) {
        if (row < 0 || row > 7 || col < 0 || col > 7) {
            throw new DomainException("BAD_REQUEST", "Square out of bounds");
        }
        return new Square(row, col);
    }

    public static Square of(String notation) {
        if (notation == null || notation.length() != 2) {
            throw new DomainException("BAD_REQUEST", "Invalid square notation");
        }
        String normalized = notation.trim().toLowerCase();
        char file = normalized.charAt(0);
        char rank = normalized.charAt(1);
        if (file < 'a' || file > 'h' || rank < '1' || rank > '8') {
            throw new DomainException("BAD_REQUEST", "Invalid square notation: " + notation);
        }
        return new Square(8 - (rank - '0'), file - 'a');
    }

    public String toNotation() {
        return "" + (char) ('a' + col) + (8 - row);
    }
}