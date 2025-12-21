package com.tassi;
import com.tassi.exception.ApiConnectionException;

import java.util.HashMap;
import java.util.Map;

/**
 * Gestion des expéditions
 */
public class Shipment extends Resource {

    public Shipment() {
        super();
    }

    public Shipment(Object id) {
        super(id);
    }

    /**
     * Crée une expédition et retourne les options de livraison
     */
    public static TassiObject create(Map<String, Object> params) throws ApiConnectionException {
        return create(params, null);
    }

    public static TassiObject create(Map<String, Object> params, Map<String, String> headers) throws ApiConnectionException {
        TassiResponse response = staticRequest("POST", "/shipments", params, headers);
        return Util.toTassiObject(response.getData());
    }

    /**
     * Confirme une expédition avec la route choisie
     */
    public static TassiObject confirm(int routeId) throws ApiConnectionException {
        return confirm(routeId, null);
    }

    public static TassiObject confirm(int routeId, Map<String, String> headers) throws ApiConnectionException {
        Map<String, Object> params = new HashMap<>();
        params.put("route_id", routeId);

        TassiResponse response = staticRequest("POST", "/shipments/confirm", params, headers);
        return Util.toTassiObject(response.getData());
    }
}