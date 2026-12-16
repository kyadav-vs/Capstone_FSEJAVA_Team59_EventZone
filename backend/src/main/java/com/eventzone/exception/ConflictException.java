package com.eventzone.exception;

/** The request clashes with existing data (duplicate name, row still in use). It becomes a 409 response. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
