package com.tassi.exception;

import com.tassi.TassiException;

import okhttp3.Request;
import okhttp3.Response;

/**
 * Exception pour les erreurs de connexion à l'API
 */
public class ApiConnectionException extends TassiException {
    private final Integer httpStatus;
    private final Request httpRequest;
    private final Response httpResponse;

    public ApiConnectionException(String message) {
        this(message, null, null, null);
    }

    public ApiConnectionException(String message, Integer httpStatus) {
        this(message, httpStatus, null, null);
    }

    public ApiConnectionException(String message, Integer httpStatus, Request httpRequest, Response httpResponse) {
        super(message);
        this.httpStatus = httpStatus;
        this.httpRequest = httpRequest;
        this.httpResponse = httpResponse;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public Request getHttpRequest() {
        return httpRequest;
    }

    public Response getHttpResponse() {
        return httpResponse;
    }
}