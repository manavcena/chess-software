package com.chess.backend.application.port.in;

import com.chess.backend.domain.Room;

public interface RoomCommandPort {
    Room createRoom(CreateRoomCommand command);

    Room joinRoom(JoinRoomCommand command);

    Room makeMove(MakeMoveCommand command);
}