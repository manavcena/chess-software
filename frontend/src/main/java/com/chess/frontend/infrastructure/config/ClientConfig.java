package com.chess.frontend.infrastructure.config;

public final class ClientConfig {

    private static ClientConfig instance;

    private final String serverUrl;

    private ClientConfig() {
        String env = System.getenv("CHESS_SERVER_URL");
        this.serverUrl = (env == null || env.isBlank()) ? "http://localhost:8080" : env.trim();
    }

    public static synchronized ClientConfig getInstance() {
        if (instance == null) {
            instance = new ClientConfig();
        }
        return instance;
    }

    public String serverUrl() {
        return serverUrl;
    }
}