package com.chess.backend.infrastructure.adapter.out;

import com.chess.backend.application.port.out.RoomRepositoryPort;
import com.chess.backend.domain.Room;
import com.chess.backend.infrastructure.json.JsonCodec;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class FileRoomRepositoryAdapter implements RoomRepositoryPort {

    private final Path filePath;

    public FileRoomRepositoryAdapter(Path filePath) {
        this.filePath = filePath;
    }

    @Override
    public synchronized void save(Room room) {
        Map<String, Room> rooms = loadAll();
        rooms.put(room.code(), room);
        writeAll(rooms);
    }

    @Override
    public synchronized Optional<Room> findByCode(String code) {
        return Optional.ofNullable(loadAll().get(code));
    }

    @Override
    public synchronized List<Room> findAll() {
        return new ArrayList<>(loadAll().values());
    }

    private Map<String, Room> loadAll() {
        Map<String, Room> rooms = new LinkedHashMap<>();
        if (!Files.exists(filePath)) {
            return rooms;
        }
        try {
            List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (!line.isBlank()) {
                    Room room = JsonCodec.decodeRoom(line);
                    rooms.put(room.code(), room);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read rooms file", e);
        }
        return rooms;
    }

    private void writeAll(Map<String, Room> rooms) {
        try {
            Path parent = filePath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = parent.resolve(filePath.getFileName().toString() + ".tmp");
            List<String> lines = new ArrayList<>();
            for (Room room : rooms.values()) {
                lines.add(JsonCodec.encodeRoom(room));
            }
            Files.write(tempFile, lines, StandardCharsets.UTF_8);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write rooms file", e);
        }
    }
}