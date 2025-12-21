package com.tassi.exception;
import com.tassi.TassiException;

/**
 * Exception pour les requêtes invalides
 */
public class InvalidRequestException extends TassiException {

    public InvalidRequestException() {
        super();
    }

    public InvalidRequestException(String message) {
        super(message);
    }

    public InvalidRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}