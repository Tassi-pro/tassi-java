package com.tassi;

import com.google.gson.JsonObject;
import com.tassi.exception.ApiConnectionException;
import com.tassi.exception.InvalidRequestException;

import java.util.Map;

/**
 * Gestion des marketplaces
 */
public class Marketplace extends Resource {

    public Marketplace() {
        super();
    }

    public Marketplace(Object id) {
        super(id);
    }

    /**
     * Récupère une marketplace par ID
     */
    public static TassiObject retrieve(Object id) throws ApiConnectionException, InvalidRequestException {
        return retrieve(id, null);
    }

    public static TassiObject retrieve(Object id, Map<String, String> headers) throws ApiConnectionException, InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException("Could not determine which URL to request: marketplace instance has invalid ID: null");
        }

        String url = "/marketplaces/" + id;
        TassiResponse response = staticRequest("GET", url, null, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has("marketplace") && data.get("marketplace").isJsonObject()
                ? data.getAsJsonObject("marketplace")
                : data;

        return Util.toTassiObject(objData);
    }

    /**
     * Met à jour une marketplace
     */
    public static TassiObject update(Object id, Map<String, Object> params) throws ApiConnectionException, InvalidRequestException {
        return update(id, params, null);
    }

    public static TassiObject update(Object id, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException, InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException("Could not determine which URL to request: marketplace instance has invalid ID: null");
        }

        String url = "/marketplaces/" + id;
        TassiResponse response = staticRequest("PUT", url, params, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has("marketplace") && data.get("marketplace").isJsonObject()
                ? data.getAsJsonObject("marketplace")
                : data;

        return Util.toTassiObject(objData);
    }

    /**
     * Récupère l'historique du wallet
     */
    public TassiObject getWalletHistory() throws ApiConnectionException, InvalidRequestException {
        return getWalletHistory(null, null);
    }

    public TassiObject getWalletHistory(Map<String, Object> params) throws ApiConnectionException, InvalidRequestException {
        return getWalletHistory(params, null);
    }

    public TassiObject getWalletHistory(Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException, InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException("Could not determine which URL to request: marketplace instance has invalid ID: null");
        }

        String url = "/marketplaces/" + id + "/wallet_history";
        TassiResponse response = staticRequest("GET", url, params, headers);
        return Util.toTassiObject(response.getData());
    }
}