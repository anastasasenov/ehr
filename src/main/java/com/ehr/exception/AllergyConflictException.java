package com.ehr.exception;

public class AllergyConflictException extends RuntimeException {

    public AllergyConflictException(String message) {
        super(message);
    }

    public AllergyConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
