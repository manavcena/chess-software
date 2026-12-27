package com.chess.backend.application.port.in;

public record JoinRoomCommand(String roomCode, String playerName) {
}