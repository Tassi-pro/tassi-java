package com.tassi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Classe de base pour tous les objets Tassi
 */
public class TassiObject {
    protected Object id;
    protected Map<String, JsonElement> data;

    public TassiObject() {
        this.data = new HashMap<>();
    }

    public TassiObject(Object id) {
        this();
        this.id = id;
    }

    public Object getId() {
        return id;
    }

    public void setId(Object id) {
        this.id = id;
    }

    /**
     * Accès aux propriétés par clé
     */
    public JsonElement get(String key) {
        if (key.equals("id") && id != null) {
            return com.google.gson.JsonParser.parseString(id.toString());
        }
        return data.get(key);
    }

    /**
     * Définir une propriété
     */
    public void set(String key, JsonElement value) {
        if (key.equals("id")) {
            this.id = value.getAsString();
        } else {
            this.data.put(key, value);
        }
    }

    /**
     * Obtenir une valeur String
     */
    public String getString(String key) {
        JsonElement element = get(key);
        return element != null && !element.isJsonNull() ? element.getAsString() : null;
    }

    /**
     * Obtenir une valeur int
     */
    public int getInt(String key) {
        JsonElement element = get(key);
        return element != null && !element.isJsonNull() ? element.getAsInt() : 0;
    }

    /**
     * Obtenir une valeur long
     */
    public long getLong(String key) {
        JsonElement element = get(key);
        return element != null && !element.isJsonNull() ? element.getAsLong() : 0L;
    }

    /**
     * Obtenir une valeur boolean
     */
    public boolean getBoolean(String key) {
        JsonElement element = get(key);
        return element != null && !element.isJsonNull() && element.getAsBoolean();
    }

    /**
     * Obtenir un sous-objet
     */
    public JsonObject getObject(String key) {
        JsonElement element = get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    /**
     * Rafraîchir l'objet avec des données JSON
     */
    public void refreshFrom(JsonObject json) {
        for (String key : json.keySet()) {
            if (key.equals("id")) {
                this.id = json.get(key).isJsonNull() ? null : json.get(key).getAsLong();
            } else {
                this.data.put(key, json.get(key));
            }
        }
    }

    /**
     * Obtenir toutes les données
     */
    public Map<String, JsonElement> getData() {
        return data;
    }

    @Override
    public String toString() {
        String idStr = id != null ? " id=" + id : "";
        return "<" + getClass().getSimpleName() + idStr + ">";
    }
}