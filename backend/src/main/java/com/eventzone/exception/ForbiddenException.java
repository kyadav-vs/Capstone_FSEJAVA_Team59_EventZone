package com.eventzone.exception;

/** The caller is logged in but not allowed to do this (wrong role, not the owner). It becomes a 403 response. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
