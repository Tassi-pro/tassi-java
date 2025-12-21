package com.tassi.exception;

import com.tassi.TassiException;

/**
 * Exception pour les erreurs d'authentification
 */
public class AuthenticationException extends TassiException {

    public AuthenticationException() {
        super();
    }

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}