package com.eventzone.error;

import java.time.Instant;

public record ApiError(Instant timestamp, String path, String error, String message) {
    static ApiError of(String path, String code, String message) {
        return new ApiError(Instant.now(), path, code, message);
    }
}
