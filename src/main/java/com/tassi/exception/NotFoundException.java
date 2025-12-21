package com.tassi.exception;

import com.tassi.TassiException;

/**
 * Exception pour les ressources non trouvées
 */
public class NotFoundException extends TassiException {

    public NotFoundException() {
        super();
    }

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}