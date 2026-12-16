package com.eventzone.exception;

/** The caller is not logged in (or the user no longer exists). It becomes a 401 response. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
