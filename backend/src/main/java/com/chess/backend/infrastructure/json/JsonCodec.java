package com.chess.backend.infrastructure.json;

import com.chess.backend.domain.DomainException;
import com.chess.backend.domain.Move;
import com.chess.backend.domain.PieceColor;
import com.chess.backend.domain.PieceType;
import com.chess.backend.domain.Room;
import com.chess.backend.domain.RoomStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonCodec {

    private JsonCodec() {
    }

    public static String encodeRoom(Room room) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        appendStringField(sb, "code", room.code()).append(',');
        appendStringField(sb, "status", room.status().name()).append(',');
        appendStringField(sb, "whitePlayer", room.whitePlayer()).append(',');
        appendStringField(sb, "blackPlayer", room.blackPlayer()).append(',');
        appendStringField(sb, "turn", room.turn().name()).append(',');
        appendStringField(sb, "winner", room.winner()).append(',');
        appendStringField(sb, "board", room.boardNotation()).append(',');
        appendStringField(sb, "createdAt", room.createdAt()).append(',');
        sb.append("\"moves\":[");
        boolean first = true;
        for (Move move : room.history()) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('{');
            sb.append("\"number\":").append(move.number()).append(',');
            appendStringField(sb, "player", move.player()).append(',');
            appendStringField(sb, "color", move.color().name()).append(',');
            appendStringField(sb, "from", move.from()).append(',');
            appendStringField(sb, "to", move.to()).append(',');
            appendStringField(sb, "piece", move.piece().name()).append(',');
            appendStringField(sb, "captured", move.captured()).append(',');
            appendStringField(sb, "playedAt", move.playedAt());
            sb.append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    public static String encodeRooms(List<Room> rooms) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rooms.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(encodeRoom(rooms.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }

    public static String encodeError(String code, String message) {
        StringBuilder sb = new StringBuilder("{");
        appendStringField(sb, "error", code).append(',');
        appendStringField(sb, "message", message == null ? "" : message);
        sb.append('}');
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    public static Room decodeRoom(String json) {
        Map<String, Object> map = parseObject(json);
        List<Move> moves = new ArrayList<>();
        Object rawMoves = map.get("moves");
        if (rawMoves instanceof List<?> list) {
            for (Object item : list) {
                Map<String, Object> m = (Map<String, Object>) item;
                moves.add(new Move(
                        ((Number) m.get("number")).intValue(),
                        asString(m.get("player")),
                        PieceColor.valueOf(asString(m.get("color"))),
                        asString(m.get("from")),
                        asString(m.get("to")),
                        PieceType.valueOf(asString(m.get("piece"))),
                        asString(m.get("captured")),
                        asString(m.get("playedAt"))
                ));
            }
        }
        return Room.restore(
                asString(map.get("code")),
                RoomStatus.valueOf(asString(map.get("status"))),
                asString(map.get("whitePlayer")),
                asString(map.get("blackPlayer")),
                PieceColor.valueOf(asString(map.get("turn"))),
                asString(map.get("winner")),
                asString(map.get("board")),
                moves,
                asString(map.get("createdAt"))
        );
    }

    public static Map<String, Object> parseObject(String json) {
        if (json == null || json.isBlank()) {
            throw new DomainException("BAD_REQUEST", "Request body is required");
        }
        Parser parser = new Parser(json);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.isAtEnd() || !(value instanceof Map<?, ?> map)) {
            throw new DomainException("BAD_REQUEST", "Invalid JSON object");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    public static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static StringBuilder appendStringField(StringBuilder sb, String key, String value) {
        sb.append('"').append(escape(key)).append("\":\"").append(escape(value)).append('"');
        return sb;
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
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
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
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

        boolean isAtEnd() {
            return pos >= input.length();
        }

        void skipWhitespace() {
            while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
                pos++;
            }
        }

        Object parseValue() {
            skipWhitespace();
            if (isAtEnd()) {
                throw new DomainException("BAD_REQUEST", "Unexpected end of JSON");
            }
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
            throw new DomainException("BAD_REQUEST", "Unexpected character in JSON");
        }

        private Map<String, Object> parseObjectValue() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++;
            skipWhitespace();
            if (!isAtEnd() && input.charAt(pos) == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseStringValue();
                skipWhitespace();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (isAtEnd()) {
                    throw new DomainException("BAD_REQUEST", "Unterminated JSON object");
                }
                char next = input.charAt(pos++);
                if (next == '}') {
                    return map;
                }
                if (next != ',') {
                    throw new DomainException("BAD_REQUEST", "Expected ',' or '}' in JSON object");
                }
            }
        }

        private List<Object> parseArrayValue() {
            List<Object> list = new ArrayList<>();
            pos++;
            skipWhitespace();
            if (!isAtEnd() && input.charAt(pos) == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (isAtEnd()) {
                    throw new DomainException("BAD_REQUEST", "Unterminated JSON array");
                }
                char next = input.charAt(pos++);
                if (next == ']') {
                    return list;
                }
                if (next != ',') {
                    throw new DomainException("BAD_REQUEST", "Expected ',' or ']' in JSON array");
                }
            }
        }

        private String parseStringValue() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (isAtEnd()) {
                        throw new DomainException("BAD_REQUEST", "Unterminated escape sequence");
                    }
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
                            if (pos + 4 > input.length()) {
                                throw new DomainException("BAD_REQUEST", "Invalid unicode escape");
                            }
                            sb.append((char) Integer.parseInt(input.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> throw new DomainException("BAD_REQUEST", "Invalid escape character");
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new DomainException("BAD_REQUEST", "Unterminated JSON string");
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
            try {
                return isFloat ? Double.parseDouble(token) : Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new DomainException("BAD_REQUEST", "Invalid JSON number");
            }
        }

        private void expect(char expected) {
            if (isAtEnd() || input.charAt(pos) != expected) {
                throw new DomainException("BAD_REQUEST", "Expected '" + expected + "' in JSON");
            }
            pos++;
        }
    }
}