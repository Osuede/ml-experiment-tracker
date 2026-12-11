package com.example.tracker.domain;

/** A run broke a validation rule (INVALID_RUN). */
public class InvalidRunException extends RuntimeException {

    public InvalidRunException(String message) {
        super(message);
    }
}
