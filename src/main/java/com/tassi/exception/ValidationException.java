package com.tassi.exception;

import com.tassi.TassiException;

/**
 * Exception pour les erreurs de validation
 */
public class ValidationException extends TassiException {

    public ValidationException() {
        super();
    }

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}