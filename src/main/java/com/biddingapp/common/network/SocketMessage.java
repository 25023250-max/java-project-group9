package com.biddingapp.common.network;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

public record SocketMessage(String type, Map<String, String> payload) {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public SocketMessage {
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }

    public static SocketMessage of(String type, Object... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("Socket payload must contain key/value pairs.");
        }
        Map<String, String> payload = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            payload.put(String.valueOf(keyValues[i]), keyValues[i + 1] == null ? "" : String.valueOf(keyValues[i + 1]));
        }
        return new SocketMessage(type, payload);
    }

    public static SocketMessage fromJson(String json) {
        try {
            return MAPPER.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid socket JSON.", e);
        }
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot encode socket JSON.", e);
        }
    }

    public String value(String key, String fallback) {
        String value = payload.get(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    public long longValue(String key, long fallback) {
        try {
            return Long.parseLong(value(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public int intValue(String key, int fallback) {
        long value = longValue(key, fallback);
        return value < Integer.MIN_VALUE || value > Integer.MAX_VALUE ? fallback : (int) value;
    }

    public boolean booleanValue(String key) {
        String value = value(key, "false");
        return "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value) || "1".equals(value);
    }
}
