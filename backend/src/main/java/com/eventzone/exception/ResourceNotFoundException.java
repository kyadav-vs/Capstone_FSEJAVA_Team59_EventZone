package com.eventzone.exception;

/** Throw this from a service when something is not found. It becomes a 404 response. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
