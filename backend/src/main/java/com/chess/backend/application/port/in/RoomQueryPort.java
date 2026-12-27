package com.chess.backend.application.port.in;

import com.chess.backend.domain.Room;

import java.util.List;

public interface RoomQueryPort {
    Room getRoom(String roomCode);

    List<Room> listRooms();
}
