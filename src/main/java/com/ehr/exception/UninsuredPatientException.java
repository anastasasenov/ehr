package com.ehr.exception;

public class UninsuredPatientException extends RuntimeException {

    public UninsuredPatientException(String message) {
        super(message);
    }

    public UninsuredPatientException(String message, Throwable cause) {
        super(message, cause);
    }
}
