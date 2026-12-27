package com.chess.backend.domain;

public interface MoveValidator {
    void validate(Board board, Square from, Square to, PieceColor turn);
}