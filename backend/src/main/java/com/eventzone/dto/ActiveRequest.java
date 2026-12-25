package com.eventzone.dto;

import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/admin/events/{id}/active and PUT /api/admin/users/{id}/active: { "active": true | false } */
public record ActiveRequest(@NotNull(message = "Field is required") Boolean active) {
}
