package com.chess.frontend.infrastructure.json;

import com.chess.frontend.domain.MoveRecord;
import com.chess.frontend.domain.RoomSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClientJsonCodec {

    private ClientJsonCodec() {
    }

    public static String encodePlayer(String playerName) {
        return "{\"playerName\":\"" + escape(playerName) + "\"}";
    }

    public static String encodeMove(String playerName, String from, String to) {
        return "{\"playerName\":\"" + escape(playerName)
                + "\",\"from\":\"" + escape(from)
                + "\",\"to\":\"" + escape(to) + "\"}";
    }

    public static RoomSnapshot decodeRoom(String json) {
        Object parsed = new Parser(json).parseValue();
        if (!(parsed instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Expected room JSON object");
        }
        return mapToRoom(map);
    }

    public static List<RoomSnapshot> decodeRooms(String json) {
        Object parsed = new Parser(json).parseValue();
        if (!(parsed instanceof List<?> list)) {
            throw new IllegalStateException("Expected room JSON array");
        }
        List<RoomSnapshot> rooms = new ArrayList<>();
        for (Object item : list) {
            rooms.add(mapToRoom((Map<?, ?>) item));
        }
        return rooms;
    }

    public static String decodeError(String json) {
        try {
            Object parsed = new Parser(json).parseValue();
            if (parsed instanceof Map<?, ?> map) {
                String message = asString(map.get("message"));
                if (!message.isEmpty()) {
                    return message;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return json;
    }

    private static RoomSnapshot mapToRoom(Map<?, ?> map) {
        List<MoveRecord> moves = new ArrayList<>();
        Object rawMoves = map.get("moves");
        if (rawMoves instanceof List<?> list) {
            for (Object item : list) {
                Map<?, ?> m = (Map<?, ?>) item;
                moves.add(new MoveRecord(
                        ((Number) m.get("number")).intValue(),
                        asString(m.get("player")),
                        asString(m.get("color")),
                        asString(m.get("from")),
                        asString(m.get("to")),
                        asString(m.get("piece")),
                        asString(m.get("captured")),
                        asString(m.get("playedAt"))
                ));
            }
        }
        return new RoomSnapshot(
                asString(map.get("code")),
                asString(map.get("status")),
                asString(map.get("whitePlayer")),
                asString(map.get("blackPlayer")),
                asString(map.get("turn")),
                asString(map.get("winner")),
                asString(map.get("board")),
                asString(map.get("createdAt")),
                moves
        );
    }

    private static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String escape(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private static final class Parser {
        private final String input;
        private int pos;

        Parser(String input) {
            this.input = input;
        }

        private void skipWhitespace() {
            while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
                pos++;
            }
        }

        Object parseValue() {
            skipWhitespace();
            char c = input.charAt(pos);
            if (c == '{') {
                return parseObjectValue();
            }
            if (c == '[') {
                return parseArrayValue();
            }
            if (c == '"') {
                return parseStringValue();
            }
            if (c == 't' && input.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (c == 'f' && input.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            if (c == 'n' && input.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            if (c == '-' || Character.isDigit(c)) {
                return parseNumberValue();
            }
            throw new IllegalStateException("Unexpected JSON token");
        }

        private Map<String, Object> parseObjectValue() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++;
            skipWhitespace();
            if (input.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseStringValue();
                skipWhitespace();
                pos++;
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                char next = input.charAt(pos++);
                if (next == '}') {
                    return map;
                }
            }
        }

        private List<Object> parseArrayValue() {
            List<Object> list = new ArrayList<>();
            pos++;
            skipWhitespace();
            if (input.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                char next = input.charAt(pos++);
                if (next == ']') {
                    return list;
                }
            }
        }

        private String parseStringValue() {
            pos++;
            StringBuilder sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    char escaped = input.charAt(pos++);
                    switch (escaped) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            sb.append((char) Integer.parseInt(input.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> sb.append(escaped);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalStateException("Unterminated JSON string");
        }

        private Number parseNumberValue() {
            int start = pos;
            if (input.charAt(pos) == '-') {
                pos++;
            }
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                pos++;
            }
            boolean isFloat = false;
            if (pos < input.length() && input.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                    pos++;
                }
            }
            String token = input.substring(start, pos);
            return isFloat ? Double.parseDouble(token) : Long.parseLong(token);
        }
    }
}