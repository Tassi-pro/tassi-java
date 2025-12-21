package com.tassi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fonctions utilitaires
 */
public class Util {

    /**
     * Convertit un JsonObject en TassiObject
     */
    public static TassiObject toTassiObject(JsonObject data) {
        TassiObject obj = new TassiObject();
        obj.refreshFrom(data);
        return obj;
    }

    /**
     * Convertit un JsonArray en liste de TassiObject
     */
    public static List<TassiObject> toTassiObjectList(JsonArray data) {
        List<TassiObject> list = new ArrayList<>();
        for (JsonElement element : data) {
            if (element.isJsonObject()) {
                list.add(toTassiObject(element.getAsJsonObject()));
            }
        }
        return list;
    }

    /**
     * Pluralise un nom de classe
     */
    public static String pluralize(String word) {
        if (word == null || word.isEmpty()) {
            return word;
        }

        if (word.endsWith("y")) {
            return word.substring(0, word.length() - 1) + "ies";
        }

        if (word.endsWith("s")) {
            return word + "es";
        }

        return word + "s";
    }

    /**
     * Convertit une Map en JsonObject
     */
    public static JsonObject mapToJson(Map<String, Object> map) {
        JsonObject json = new JsonObject();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            addToJson(json, entry.getKey(), entry.getValue());
        }
        return json;
    }

    @SuppressWarnings("unchecked")
    private static void addToJson(JsonObject json, String key, Object value) {
        if (value == null) {
            json.addProperty(key, (String) null);
        } else if (value instanceof String) {
            json.addProperty(key, (String) value);
        } else if (value instanceof Number) {
            json.addProperty(key, (Number) value);
        } else if (value instanceof Boolean) {
            json.addProperty(key, (Boolean) value);
        } else if (value instanceof Map) {
            json.add(key, mapToJson((Map<String, Object>) value));
        } else if (value instanceof List) {
            JsonArray array = new JsonArray();
            for (Object item : (List<?>) value) {
                if (item instanceof Map) {
                    array.add(mapToJson((Map<String, Object>) item));
                } else if (item instanceof String) {
                    array.add((String) item);
                } else if (item instanceof Number) {
                    array.add((Number) item);
                } else if (item instanceof Boolean) {
                    array.add((Boolean) item);
                }
            }
            json.add(key, array);
        } else {
            json.addProperty(key, value.toString());
        }
    }
}