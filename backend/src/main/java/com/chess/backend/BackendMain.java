package com.chess.backend;

import com.chess.backend.application.port.out.RoomRepositoryPort;
import com.chess.backend.application.service.RoomService;
import com.chess.backend.domain.BasicMoveValidator;
import com.chess.backend.infrastructure.adapter.in.HttpRoomAdapter;
import com.chess.backend.infrastructure.adapter.out.FileRoomRepositoryAdapter;
import com.chess.backend.infrastructure.adapter.out.LoggingRoomRepositoryDecorator;
import com.chess.backend.infrastructure.config.AppConfig;

import java.io.IOException;
import java.nio.file.Path;

public final class BackendMain {

    public static void main(String[] args) throws IOException {
        AppConfig config = AppConfig.getInstance();
        RoomRepositoryPort fileRepository = new FileRoomRepositoryAdapter(Path.of(config.dataFile()));
        RoomRepositoryPort repository = new LoggingRoomRepositoryDecorator(fileRepository);
        RoomService roomService = new RoomService(repository, new BasicMoveValidator());
        HttpRoomAdapter server = new HttpRoomAdapter(config.port(), roomService, roomService);
        server.start();
        System.out.println("Chess backend listening on http://localhost:" + config.port() + " (store: " + config.dataFile() + ")");
    }
}