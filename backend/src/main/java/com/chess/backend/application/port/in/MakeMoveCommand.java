package com.chess.backend.application.port.in;

public record MakeMoveCommand(String roomCode, String playerName, String from, String to) {
}