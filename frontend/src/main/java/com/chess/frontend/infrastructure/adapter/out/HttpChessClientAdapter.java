package com.chess.frontend.infrastructure.adapter.out;

import com.chess.frontend.application.port.out.ChessServicePort;
import com.chess.frontend.domain.RoomSnapshot;
import com.chess.frontend.infrastructure.json.ClientJsonCodec;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public final class HttpChessClientAdapter implements ChessServicePort {

    private final String baseUrl;
    private final HttpClient httpClient;

    public HttpChessClientAdapter(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    @Override
    public RoomSnapshot createRoom(String playerName) {
        String response = sendPost("/api/rooms", ClientJsonCodec.encodePlayer(playerName));
        return ClientJsonCodec.decodeRoom(response);
    }

    @Override
    public RoomSnapshot joinRoom(String roomCode, String playerName) {
        String response = sendPost("/api/rooms/" + roomCode + "/join", ClientJsonCodec.encodePlayer(playerName));
        return ClientJsonCodec.decodeRoom(response);
    }

    @Override
    public RoomSnapshot makeMove(String roomCode, String playerName, String from, String to) {
        String response = sendPost("/api/rooms/" + roomCode + "/moves", ClientJsonCodec.encodeMove(playerName, from, to));
        return ClientJsonCodec.decodeRoom(response);
    }

    @Override
    public RoomSnapshot getRoom(String roomCode) {
        String response = sendGet("/api/rooms/" + roomCode);
        return ClientJsonCodec.decodeRoom(response);
    }

    @Override
    public List<RoomSnapshot> listRooms() {
        String response = sendGet("/api/rooms");
        return ClientJsonCodec.decodeRooms(response);
    }

    private String sendGet(String path) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        return execute(request);
    }

    private String sendPost(String path, String jsonBody) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return execute(request);
    }

    private String execute(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException(ClientJsonCodec.decodeError(response.body()));
            }
            return response.body();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot reach backend at " + baseUrl);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request interrupted");
        }
    }
}