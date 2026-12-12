package com.ehr.exception;

public class OverdoseException extends RuntimeException {

    public OverdoseException(String message) {
        super(message);
    }

    public OverdoseException(String message, Throwable cause) {
        super(message, cause);
    }
}
