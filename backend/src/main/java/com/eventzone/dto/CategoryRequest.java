package com.eventzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/categories and PUT /api/categories/{id} (admin). */
public record CategoryRequest(
        @NotBlank(message = "Field is required") @Size(max = 100, message = "Must be at most 100 characters") String name) {
}
