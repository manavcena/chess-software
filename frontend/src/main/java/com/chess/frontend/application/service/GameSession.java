package com.chess.frontend.application.service;

import com.chess.frontend.application.command.MoveActionCommand;
import com.chess.frontend.application.port.out.ChessServicePort;
import com.chess.frontend.domain.GameStateObserver;
import com.chess.frontend.domain.MoveRecord;
import com.chess.frontend.domain.RoomSnapshot;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class GameSession {

    private static final String INITIAL_BOARD = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR";

    private final ChessServicePort service;
    private final List<GameStateObserver> observers = new ArrayList<>();

    private RoomSnapshot currentRoom;
    private List<RoomSnapshot> rooms = List.of();
    private Integer replayStep;
    private String playerName = "";
    private String message = "Enter your name and create or join a room.";
    private boolean error;

    public GameSession(ChessServicePort service) {
        this.service = service;
    }

    public void addObserver(GameStateObserver observer) {
        observers.add(observer);
        notifyObservers();
    }

    public void createRoom(String playerName) {
        try {
            String cleanName = requirePlayer(playerName);
            this.playerName = cleanName;
            this.currentRoom = service.createRoom(cleanName);
            this.replayStep = null;
            this.rooms = service.listRooms();
            setMessage("Room created: " + currentRoom.code(), false);
        } catch (RuntimeException e) {
            setMessage(e.getMessage(), true);
        }
    }

    public void joinRoom(String roomCode, String playerName) {
        try {
            String cleanName = requirePlayer(playerName);
            String cleanCode = requireCode(roomCode);
            this.playerName = cleanName;
            this.currentRoom = service.joinRoom(cleanCode, cleanName);
            this.replayStep = null;
            this.rooms = service.listRooms();
            setMessage("Joined room " + currentRoom.code(), false);
        } catch (RuntimeException e) {
            setMessage(e.getMessage(), true);
        }
    }

    public void openRoom(String roomCode, String currentPlayerInput) {
        try {
            String cleanCode = requireCode(roomCode);
            if (currentPlayerInput != null && !currentPlayerInput.isBlank()) {
                this.playerName = currentPlayerInput.trim();
            }
            this.currentRoom = service.getRoom(cleanCode);
            this.replayStep = null;
            setMessage("Opened room " + currentRoom.code(), false);
        } catch (RuntimeException e) {
            setMessage(e.getMessage(), true);
        }
    }

    public void refreshRooms() {
        try {
            this.rooms = service.listRooms();
            if (currentRoom != null) {
                this.currentRoom = service.getRoom(currentRoom.code());
            }
            notifyObservers();
        } catch (RuntimeException e) {
            setMessage(e.getMessage(), true);
        }
    }

    public RoomSnapshot fetchCurrentRoom() {
        if (currentRoom == null) {
            return null;
        }
        return service.getRoom(currentRoom.code());
    }

    public void applyPolledRoom(RoomSnapshot polled) {
        if (polled != null && currentRoom != null && currentRoom.code().equals(polled.code())) {
            this.currentRoom = polled;
            notifyObservers();
        }
    }

    public void playMove(String from, String to, String playerInput) {
        if (currentRoom == null) {
            setMessage("Open or create a room first.", true);
            return;
        }
        if (replayStep != null) {
            setMessage("Exit replay mode to make a move.", true);
            return;
        }
        try {
            String activePlayer = (playerInput != null && !playerInput.isBlank())
                    ? playerInput.trim()
                    : this.playerName;
            this.playerName = requirePlayer(activePlayer);
            MoveActionCommand command = new MoveActionCommand(currentRoom.code(), this.playerName, from, to);
            this.currentRoom = command.execute(service);
            setMessage("Move played: " + from + "-" + to, false);
        } catch (RuntimeException e) {
            setMessage(e.getMessage(), true);
        }
    }

    public void replayStart() {
        if (currentRoom != null) {
            this.replayStep = 0;
            setMessage("Replay mode: start position", false);
        }
    }

    public void replayPrev() {
        if (currentRoom == null) {
            return;
        }
        int current = replayStep == null ? currentRoom.moves().size() : replayStep;
        this.replayStep = Math.max(0, current - 1);
        setMessage("Replay mode: move " + replayStep + " / " + currentRoom.moves().size(), false);
    }

    public void replayNext() {
        if (currentRoom == null) {
            return;
        }
        int total = currentRoom.moves().size();
        int current = replayStep == null ? total : replayStep;
        if (current + 1 >= total) {
            this.replayStep = null;
            setMessage("Live mode", false);
        } else {
            this.replayStep = current + 1;
            setMessage("Replay mode: move " + replayStep + " / " + total, false);
        }
    }

    public void replayLive() {
        if (currentRoom != null) {
            this.replayStep = null;
            setMessage("Live mode", false);
        }
    }

    public String currentRoomCode() {
        return currentRoom == null ? "" : currentRoom.code();
    }

    private String computeDisplayBoard() {
        if (currentRoom == null) {
            return INITIAL_BOARD;
        }
        if (replayStep == null) {
            return currentRoom.board();
        }
        return reconstructBoard(currentRoom, replayStep);
    }

    private String reconstructBoard(RoomSnapshot room, int steps) {
        char[][] grid = parseBoard(INITIAL_BOARD);
        Iterator<MoveRecord> iterator = room.iterator();
        int count = 0;
        while (iterator.hasNext() && count < steps) {
            MoveRecord move = iterator.next();
            int fromRow = 8 - (move.from().charAt(1) - '0');
            int fromCol = move.from().charAt(0) - 'a';
            int toRow = 8 - (move.to().charAt(1) - '0');
            int toCol = move.to().charAt(0) - 'a';
            char piece = grid[fromRow][fromCol];
            grid[fromRow][fromCol] = '.';
            if ((piece == 'P' && toRow == 0) || (piece == 'p' && toRow == 7)) {
                piece = piece == 'P' ? 'Q' : 'q';
            }
            grid[toRow][toCol] = piece;
            count++;
        }
        return encodeBoard(grid);
    }

    private char[][] parseBoard(String notation) {
        char[][] grid = new char[8][8];
        String[] ranks = notation.split("/");
        for (int row = 0; row < 8; row++) {
            int col = 0;
            for (int i = 0; i < ranks[row].length(); i++) {
                char c = ranks[row].charAt(i);
                if (Character.isDigit(c)) {
                    int empty = c - '0';
                    for (int k = 0; k < empty; k++) {
                        grid[row][col++] = '.';
                    }
                } else {
                    grid[row][col++] = c;
                }
            }
        }
        return grid;
    }

    private String encodeBoard(char[][] grid) {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            if (row > 0) {
                sb.append('/');
            }
            int empty = 0;
            for (int col = 0; col < 8; col++) {
                char c = grid[row][col];
                if (c == '.') {
                    empty++;
                } else {
                    if (empty > 0) {
                        sb.append(empty);
                        empty = 0;
                    }
                    sb.append(c);
                }
            }
            if (empty > 0) {
                sb.append(empty);
            }
        }
        return sb.toString();
    }

    private void setMessage(String message, boolean error) {
        this.message = message;
        this.error = error;
        notifyObservers();
    }

    private void notifyObservers() {
        String board = computeDisplayBoard();
        boolean replaying = replayStep != null;
        int step = currentRoom == null ? 0 : (replayStep == null ? currentRoom.moves().size() : replayStep);
        String lastFrom = "";
        String lastTo = "";
        if (currentRoom != null && step > 0 && step <= currentRoom.moves().size()) {
            MoveRecord move = currentRoom.moves().get(step - 1);
            lastFrom = move.from();
            lastTo = move.to();
        }
        for (GameStateObserver observer : observers) {
            observer.onStateChanged(currentRoom, rooms, board, step, replaying, playerName, lastFrom, lastTo, message, error);
        }
    }

    private String requirePlayer(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Player name is required");
        }
        return raw.trim();
    }

    private String requireCode(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Room code is required");
        }
        return raw.trim().toUpperCase();
    }
}