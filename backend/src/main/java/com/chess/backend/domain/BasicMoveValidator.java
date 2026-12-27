package com.chess.backend.domain;

public class BasicMoveValidator implements MoveValidator {

    @Override
    public void validate(Board board, Square from, Square to, PieceColor turn) {
        if (from.equals(to)) {
            throw new DomainException("INVALID_MOVE", "Source and destination squares must differ");
        }
        Piece piece = board.pieceAt(from);
        if (piece == null) {
            throw new DomainException("INVALID_MOVE", "No piece on source square " + from.toNotation());
        }
        if (piece.color() != turn) {
            throw new DomainException("INVALID_MOVE", "Piece does not belong to current turn");
        }
        Piece target = board.pieceAt(to);
        if (target != null && target.color() == turn) {
            throw new DomainException("INVALID_MOVE", "Cannot capture your own piece");
        }
        if (!isGeometryValid(board, piece, from, to, target)) {
            throw new DomainException("INVALID_MOVE", "Illegal " + piece.type().name().toLowerCase() + " move");
        }
    }

    private boolean isGeometryValid(Board board, Piece piece, Square from, Square to, Piece target) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        int absDr = Math.abs(dr);
        int absDc = Math.abs(dc);
        return switch (piece.type()) {
            case PAWN -> isValidPawnMove(board, piece.color(), from, to, dr, absDc, target);
            case KNIGHT -> (absDr == 2 && absDc == 1) || (absDr == 1 && absDc == 2);
            case BISHOP -> absDr == absDc && board.isPathClear(from, to);
            case ROOK -> (dr == 0 || dc == 0) && board.isPathClear(from, to);
            case QUEEN -> (dr == 0 || dc == 0 || absDr == absDc) && board.isPathClear(from, to);
            case KING -> absDr <= 1 && absDc <= 1;
        };
    }

    private boolean isValidPawnMove(Board board, PieceColor color, Square from, Square to, int dr, int absDc, Piece target) {
        int direction = color == PieceColor.WHITE ? -1 : 1;
        int startRow = color == PieceColor.WHITE ? 6 : 1;
        if (absDc == 0 && target == null) {
            if (dr == direction) {
                return true;
            }
            if (from.row() == startRow && dr == 2 * direction) {
                return board.isPathClear(from, to);
            }
        }
        return absDc == 1 && dr == direction && target != null;
    }
}