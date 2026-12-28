package com.chess.frontend.domain;

public record MoveRecord(
        int number,
        String player,
        String color,
        String from,
        String to,
        String piece,
        String captured,
        String playedAt
) {
    public String format() {
        String captureMark = captured.isEmpty() ? "" : " x" + captured.toLowerCase();
        return number + ". " + from + "-" + to + captureMark + " (" + player + ")";
    }
}