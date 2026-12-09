package com.eventzone.exception;

/** Throw this from a service for a business rule failure (e.g. not enough seats). It becomes a 400 response. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
