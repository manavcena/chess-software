package com.chess.backend.domain;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;

public final class Room {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String code;
    private final RoomStatus status;
    private final String whitePlayer;
    private final String blackPlayer;
    private final PieceColor turn;
    private final String winner;
    private final Board board;
    private final MoveHistory history;
    private final String createdAt;

    private Room(
            String code,
            RoomStatus status,
            String whitePlayer,
            String blackPlayer,
            PieceColor turn,
            String winner,
            Board board,
            MoveHistory history,
            String createdAt
    ) {
        this.code = code;
        this.status = status;
        this.whitePlayer = whitePlayer;
        this.blackPlayer = blackPlayer;
        this.turn = turn;
        this.winner = winner;
        this.board = board;
        this.history = history;
        this.createdAt = createdAt;
    }

    public static Room create(String hostPlayer) {
        String player = requireName(hostPlayer);
        return new Room(
                generateCode(),
                RoomStatus.WAITING,
                player,
                "",
                PieceColor.WHITE,
                "",
                Board.initial(),
                MoveHistory.empty(),
                Instant.now().toString()
        );
    }

    public static Room restore(
            String code,
            RoomStatus status,
            String whitePlayer,
            String blackPlayer,
            PieceColor turn,
            String winner,
            String boardNotation,
            List<Move> moves,
            String createdAt
    ) {
        return new Room(
                code,
                status,
                whitePlayer,
                blackPlayer,
                turn,
                winner,
                Board.fromNotation(boardNotation),
                MoveHistory.from(moves),
                createdAt
        );
    }

    public Room join(String playerName) {
        String player = requireName(playerName);
        if (status != RoomStatus.WAITING) {
            throw new DomainException("CONFLICT", "Room is no longer waiting for a player");
        }
        if (whitePlayer.equalsIgnoreCase(player)) {
            throw new DomainException("CONFLICT", "Choose a different name from the host player");
        }
        return new Room(
                code,
                RoomStatus.IN_PROGRESS,
                whitePlayer,
                player,
                turn,
                winner,
                board,
                history,
                createdAt
        );
    }

    public Room playMove(String playerName, Square from, Square to, MoveValidator validator) {
        String player = requireName(playerName);
        if (status != RoomStatus.IN_PROGRESS) {
            throw new DomainException("CONFLICT", "Game is not in progress");
        }
        String expectedPlayer = turn == PieceColor.WHITE ? whitePlayer : blackPlayer;
        if (!expectedPlayer.equals(player)) {
            throw new DomainException("CONFLICT", "It is " + expectedPlayer + "'s turn");
        }
        validator.validate(board, from, to, turn);
        Piece moved = board.pieceAt(from);
        MoveResult result = board.movePiece(from, to);
        Move newMove = Move.of(history.size() + 1, player, turn, from, to, moved, result.captured());
        MoveHistory nextHistory = history.append(newMove);
        boolean kingCaptured = result.captured() != null && result.captured().type() == PieceType.KING;
        RoomStatus nextStatus = kingCaptured ? RoomStatus.FINISHED : status;
        PieceColor nextTurn = kingCaptured ? turn : turn.opposite();
        String nextWinner = kingCaptured ? turn.name() : winner;
        return new Room(
                code,
                nextStatus,
                whitePlayer,
                blackPlayer,
                nextTurn,
                nextWinner,
                result.board(),
                nextHistory,
                createdAt
        );
    }

    private static String requireName(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new DomainException("BAD_REQUEST", "Player name is required");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 30) {
            throw new DomainException("BAD_REQUEST", "Player name must be 30 characters or fewer");
        }
        return trimmed;
    }

    private static String generateCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            builder.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return builder.toString();
    }

    public String code() {
        return code;
    }

    public RoomStatus status() {
        return status;
    }

    public String whitePlayer() {
        return whitePlayer;
    }

    public String blackPlayer() {
        return blackPlayer;
    }

    public PieceColor turn() {
        return turn;
    }

    public String winner() {
        return winner;
    }

    public String boardNotation() {
        return board.toNotation();
    }

    public MoveHistory history() {
        return history;
    }

    public String createdAt() {
        return createdAt;
    }
}