package com.chess.frontend.domain;

import java.util.List;

public interface GameStateObserver {
    void onStateChanged(
            RoomSnapshot room,
            List<RoomSnapshot> rooms,
            String displayBoard,
            int replayStep,
            boolean replaying,
            String playerName,
            String lastMoveFrom,
            String lastMoveTo,
            String message,
            boolean error
    );
}