package com.chess.backend.infrastructure.adapter.in;

import com.chess.backend.application.port.in.CreateRoomCommand;
import com.chess.backend.application.port.in.JoinRoomCommand;
import com.chess.backend.application.port.in.MakeMoveCommand;
import com.chess.backend.application.port.in.RoomCommandPort;
import com.chess.backend.application.port.in.RoomQueryPort;
import com.chess.backend.domain.DomainException;
import com.chess.backend.domain.Room;
import com.chess.backend.infrastructure.json.JsonCodec;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;

public final class HttpRoomAdapter {

    private final RoomCommandPort commandPort;
    private final RoomQueryPort queryPort;
    private final HttpServer server;

    public HttpRoomAdapter(int port, RoomCommandPort commandPort, RoomQueryPort queryPort) throws IOException {
        this.commandPort = commandPort;
        this.queryPort = queryPort;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/api/health", this::handleHealth);
        this.server.createContext("/api/rooms", this::handleRooms);
        this.server.setExecutor(Executors.newFixedThreadPool(4));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, JsonCodec.encodeError("METHOD_NOT_ALLOWED", "Use GET"));
            return;
        }
        sendJson(exchange, 200, "{\"status\":\"UP\"}");
    }

    private void handleRooms(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath();
            String[] segments = path.split("/");

            if (path.equals("/api/rooms") || path.equals("/api/rooms/")) {
                if ("GET".equals(method)) {
                    sendJson(exchange, 200, JsonCodec.encodeRooms(queryPort.listRooms()));
                    return;
                }
                if ("POST".equals(method)) {
                    Map<String, Object> body = JsonCodec.parseObject(readBody(exchange));
                    String playerName = JsonCodec.asString(body.get("playerName"));
                    Room room = commandPort.createRoom(new CreateRoomCommand(playerName));
                    sendJson(exchange, 201, JsonCodec.encodeRoom(room));
                    return;
                }
                sendJson(exchange, 405, JsonCodec.encodeError("METHOD_NOT_ALLOWED", "Unsupported method"));
                return;
            }

            if (segments.length == 4 && "GET".equals(method)) {
                Room room = queryPort.getRoom(segments[3]);
                sendJson(exchange, 200, JsonCodec.encodeRoom(room));
                return;
            }

            if (segments.length == 5 && "POST".equals(method) && "join".equals(segments[4])) {
                Map<String, Object> body = JsonCodec.parseObject(readBody(exchange));
                String playerName = JsonCodec.asString(body.get("playerName"));
                Room room = commandPort.joinRoom(new JoinRoomCommand(segments[3], playerName));
                sendJson(exchange, 200, JsonCodec.encodeRoom(room));
                return;
            }

            if (segments.length == 5 && "POST".equals(method) && "moves".equals(segments[4])) {
                Map<String, Object> body = JsonCodec.parseObject(readBody(exchange));
                MakeMoveCommand command = new MakeMoveCommand(
                        segments[3],
                        JsonCodec.asString(body.get("playerName")),
                        JsonCodec.asString(body.get("from")),
                        JsonCodec.asString(body.get("to"))
                );
                Room room = commandPort.makeMove(command);
                sendJson(exchange, 200, JsonCodec.encodeRoom(room));
                return;
            }

            sendJson(exchange, 404, JsonCodec.encodeError("NOT_FOUND", "Endpoint not found"));
        } catch (DomainException e) {
            sendJson(exchange, mapStatus(e.code()), JsonCodec.encodeError(e.code(), e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, JsonCodec.encodeError("INTERNAL_ERROR", e.getMessage()));
        }
    }

    private int mapStatus(String code) {
        return switch (code) {
            case "NOT_FOUND" -> 404;
            case "CONFLICT", "INVALID_MOVE" -> 409;
            default -> 400;
        };
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}