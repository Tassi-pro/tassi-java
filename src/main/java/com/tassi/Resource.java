package com.tassi;

import com.google.gson.JsonObject;
import com.tassi.exception.ApiConnectionException;
import com.tassi.exception.InvalidRequestException;

import java.util.Map;

/**
 * Classe de base pour toutes les ressources API
 */
public abstract class Resource extends TassiObject {
    private static Requestor requestor = null;

    protected Resource() {
        super();
    }

    protected Resource(Object id) {
        super(id);
    }

    public static void setRequestor(Requestor requestor) {
        Resource.requestor = requestor;
    }

    protected static Requestor getRequestor() {
        if (requestor == null) {
            requestor = new Requestor();
        }
        return requestor;
    }

    protected static String className(Class<? extends Resource> clazz) {
        return clazz.getSimpleName().toLowerCase();
    }

    protected static String classPath(Class<? extends Resource> clazz) {
        String name = className(clazz);
        return "/" + Util.pluralize(name);
    }

    protected static String resourcePath(Class<? extends Resource> clazz, Object id) throws InvalidRequestException {
        if (id == null) {
            String klass = className(clazz);
            throw new InvalidRequestException(
                    "Could not determine which URL to request: " + klass + " instance has invalid ID: null"
            );
        }
        return classPath(clazz) + "/" + id;
    }

    public String instanceUrl() throws InvalidRequestException {
        if (id == null) {
            throw new InvalidRequestException(
                    "Could not determine which URL to request: " + getClass().getSimpleName() + " instance has invalid ID: null"
            );
        }
        String name = getClass().getSimpleName().toLowerCase();
        return "/" + Util.pluralize(name) + "/" + id;
    }

    protected static TassiResponse staticRequest(String method, String url, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException {
        return getRequestor().request(method, url, params, headers);
    }

    protected static TassiObject retrieve(Class<? extends Resource> clazz, Object id, Map<String, String> headers)
            throws ApiConnectionException, InvalidRequestException {
        String url = resourcePath(clazz, id);
        String classNameStr = className(clazz);

        TassiResponse response = staticRequest("GET", url, null, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has(classNameStr) && data.get(classNameStr).isJsonObject()
                ? data.getAsJsonObject(classNameStr)
                : data;

        return Util.toTassiObject(objData);
    }

    protected static TassiObject all(Class<? extends Resource> clazz, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException {
        String path = classPath(clazz);
        TassiResponse response = staticRequest("GET", path, params, headers);
        return Util.toTassiObject(response.getData());
    }

    protected static TassiObject create(Class<? extends Resource> clazz, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException {
        String url = classPath(clazz);
        String classNameStr = className(clazz);

        TassiResponse response = staticRequest("POST", url, params, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has(classNameStr) && data.get(classNameStr).isJsonObject()
                ? data.getAsJsonObject(classNameStr)
                : data;

        return Util.toTassiObject(objData);
    }

    protected static TassiObject update(Class<? extends Resource> clazz, Object id, Map<String, Object> params, Map<String, String> headers)
            throws ApiConnectionException, InvalidRequestException {
        String url = resourcePath(clazz, id);
        String classNameStr = className(clazz);

        TassiResponse response = staticRequest("PUT", url, params, headers);
        JsonObject data = response.getData();

        JsonObject objData = data.has(classNameStr) && data.get(classNameStr).isJsonObject()
                ? data.getAsJsonObject(classNameStr)
                : data;

        return Util.toTassiObject(objData);
    }

    protected TassiObject delete(Map<String, String> headers) throws ApiConnectionException, InvalidRequestException {
        String url = instanceUrl();
        staticRequest("DELETE", url, null, headers);
        return this;
    }
}