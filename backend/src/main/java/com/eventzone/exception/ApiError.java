package com.eventzone.exception;

import java.time.Instant;

/**
 * Standard error body returned by every API (format from the project spec).
 * Example:
 * { "timestamp": "2026-12-09T10:00:00Z", "path": "/api/events/x", "error": "NOT_FOUND", "message": "Event not found" }
 */
public record ApiError(Instant timestamp, String path, String error, String message) {

    public static ApiError of(String path, String error, String message) {
        return new ApiError(Instant.now(), path, error, message);
    }
}
