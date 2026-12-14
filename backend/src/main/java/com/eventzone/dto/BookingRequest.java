package com.eventzone.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record BookingRequest(
		@NotNull(message = "Field is required") UUID ticketCategoryId,
		@Positive(message = "Must be at least 1") int quantity) {
}
