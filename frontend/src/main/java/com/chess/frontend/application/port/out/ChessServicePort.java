package com.chess.frontend.application.port.out;

import com.chess.frontend.domain.RoomSnapshot;

import java.util.List;

public interface ChessServicePort {
    RoomSnapshot createRoom(String playerName);

    RoomSnapshot joinRoom(String roomCode, String playerName);

    RoomSnapshot makeMove(String roomCode, String playerName, String from, String to);

    RoomSnapshot getRoom(String roomCode);

    List<RoomSnapshot> listRooms();
}