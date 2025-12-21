package com.tassi;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Représente une réponse de l'API Tassi
 */
public class TassiResponse {
    private final JsonObject data;
    private final Map<String, Object> options;

    public TassiResponse(JsonObject data, Map<String, Object> options) {
        this.data = data;
        this.options = options != null ? options : new HashMap<>();
    }

    public JsonObject getData() {
        return data;
    }

    public Map<String, Object> getOptions() {
        return options;
    }
}