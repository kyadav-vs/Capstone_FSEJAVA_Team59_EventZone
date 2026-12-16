package com.eventzone.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Body of POST /api/events and PUT /api/events/{id}. */
public record EventRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotNull @Future OffsetDateTime eventDate,
        @NotBlank @Size(max = 255) String venue,
        @Size(max = 2000) @Pattern(regexp = "^(https?://.+)?$", message = "must be an http(s) URL")
        String coverImageUrl,
        @NotNull UUID categoryId) {
}
