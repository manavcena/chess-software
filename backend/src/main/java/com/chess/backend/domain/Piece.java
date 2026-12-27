package com.chess.backend.domain;

public record Piece(PieceType type, PieceColor color) {

    public static Piece of(PieceType type, PieceColor color) {
        return new Piece(type, color);
    }

    public static Piece fromChar(char c) {
        PieceColor color = Character.isUpperCase(c) ? PieceColor.WHITE : PieceColor.BLACK;
        return Piece.of(PieceType.fromSymbol(c), color);
    }

    public char toChar() {
        return color == PieceColor.WHITE ? type.symbol() : Character.toLowerCase(type.symbol());
    }
}