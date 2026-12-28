package com.chess.frontend.application.command;

import com.chess.frontend.application.port.out.ChessServicePort;
import com.chess.frontend.domain.RoomSnapshot;

public record MoveActionCommand(String roomCode, String playerName, String from, String to) {

    public RoomSnapshot execute(ChessServicePort service) {
        return service.makeMove(roomCode, playerName, from, to);
    }
}