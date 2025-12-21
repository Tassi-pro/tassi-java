package com.tassi;

/**
 * Exception de base pour toutes les erreurs Tassi
 */
public class TassiException extends Exception {

    public TassiException() {
        super();
    }

    public TassiException(String message) {
        super(message);
    }

    public TassiException(String message, Throwable cause) {
        super(message, cause);
    }

    public TassiException(Throwable cause) {
        super(cause);
    }
}