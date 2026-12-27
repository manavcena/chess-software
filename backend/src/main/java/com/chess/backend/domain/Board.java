package com.chess.backend.domain;

public final class Board {

    public static final String INITIAL_NOTATION = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR";

    private final Piece[][] grid;

    private Board(Piece[][] grid) {
        this.grid = grid;
    }

    public static Board initial() {
        return fromNotation(INITIAL_NOTATION);
    }

    public static Board fromNotation(String notation) {
        Piece[][] grid = new Piece[8][8];
        String[] ranks = notation.split("/");
        if (ranks.length != 8) {
            throw new DomainException("BAD_REQUEST", "Invalid board notation");
        }
        for (int row = 0; row < 8; row++) {
            int col = 0;
            for (int i = 0; i < ranks[row].length(); i++) {
                char c = ranks[row].charAt(i);
                if (Character.isDigit(c)) {
                    col += c - '0';
                } else {
                    grid[row][col] = Piece.fromChar(c);
                    col++;
                }
            }
            if (col != 8) {
                throw new DomainException("BAD_REQUEST", "Invalid rank width in board notation");
            }
        }
        return new Board(grid);
    }

    public Piece pieceAt(Square square) {
        return grid[square.row()][square.col()];
    }

    public MoveResult movePiece(Square from, Square to) {
        Piece[][] copy = copyGrid();
        Piece moving = copy[from.row()][from.col()];
        Piece captured = copy[to.row()][to.col()];
        copy[from.row()][from.col()] = null;
        if (moving.type() == PieceType.PAWN && (to.row() == 0 || to.row() == 7)) {
            moving = Piece.of(PieceType.QUEEN, moving.color());
        }
        copy[to.row()][to.col()] = moving;
        return new MoveResult(new Board(copy), captured);
    }

    public boolean isPathClear(Square from, Square to) {
        int stepRow = Integer.compare(to.row(), from.row());
        int stepCol = Integer.compare(to.col(), from.col());
        int row = from.row() + stepRow;
        int col = from.col() + stepCol;
        while (row != to.row() || col != to.col()) {
            if (grid[row][col] != null) {
                return false;
            }
            row += stepRow;
            col += stepCol;
        }
        return true;
    }

    public String toNotation() {
        StringBuilder builder = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            if (row > 0) {
                builder.append('/');
            }
            int empty = 0;
            for (int col = 0; col < 8; col++) {
                Piece piece = grid[row][col];
                if (piece == null) {
                    empty++;
                } else {
                    if (empty > 0) {
                        builder.append(empty);
                        empty = 0;
                    }
                    builder.append(piece.toChar());
                }
            }
            if (empty > 0) {
                builder.append(empty);
            }
        }
        return builder.toString();
    }

    private Piece[][] copyGrid() {
        Piece[][] copy = new Piece[8][8];
        for (int row = 0; row < 8; row++) {
            System.arraycopy(grid[row], 0, copy[row], 0, 8);
        }
        return copy;
    }
}