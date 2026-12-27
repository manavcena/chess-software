package com.chess.backend.infrastructure.config;

public final class AppConfig {

    private static AppConfig instance;

    private final int port;
    private final String dataFile;

    private AppConfig() {
        this.port = readPort();
        this.dataFile = readEnv("CHESS_DATA_FILE", "data/games.jsonl");
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public int port() {
        return port;
    }

    public String dataFile() {
        return dataFile;
    }

    private static int readPort() {
        String raw = readEnv("CHESS_PORT", "8080");
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return 8080;
        }
    }

    private static String readEnv(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}