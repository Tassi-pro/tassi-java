package com.tassi;

import com.google.gson.JsonObject;
import com.tassi.exception.ApiConnectionException;
import com.tassi.exception.InvalidRequestException;

import java.util.Map;

/**
 * Gestion des packages
 * Note: Nommé TassiPackage pour éviter le conflit avec java.lang.Package
 */
public class TassiPackage extends Resource {

    public TassiPackage() {
        super();
    }

    public TassiPackage(Object id) {
        super(id);
    }

    /**
     * Récupère un package par ID
     */
    public static TassiObject retrieve(Object id) throws ApiConnectionException, InvalidRequestException {
        return retrieve(id, null);
    }

    public static TassiObject retrieve(Object id, Map<String, String> headers) throws ApiConnectionException, InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException("Could not determine which URL to request: package instance has invalid ID: null");
        }

        String url = "/packages/" + id;
        TassiResponse response = staticRequest("GET", url, null, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has("package") && data.get("package").isJsonObject()
                ? data.getAsJsonObject("package")
                : data;

        return Util.toTassiObject(objData);
    }

    /**
     * Liste tous les packages
     */
    public static TassiObject all() throws ApiConnectionException {
        return all(null, null);
    }

    public static TassiObject all(Map<String, Object> params) throws ApiConnectionException {
        return all(params, null);
    }

    public static TassiObject all(Map<String, Object> params, Map<String, String> headers) throws ApiConnectionException {
        TassiResponse response = staticRequest("GET", "/packages", params, headers);
        return Util.toTassiObject(response.getData());
    }

    /**
     * Met à jour un package
     */
    public static TassiObject update(Object id, Map<String, Object> params) throws ApiConnectionException, InvalidRequestException {
        return update(id, params, null);
    }

    public static TassiObject update(Object id, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException, InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException("Could not determine which URL to request: package instance has invalid ID: null");
        }

        String url = "/packages/" + id;
        TassiResponse response = staticRequest("PUT", url, params, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has("package") && data.get("package").isJsonObject()
                ? data.getAsJsonObject("package")
                : data;

        return Util.toTassiObject(objData);
    }
}