package com.eventzone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record BookingRequest(

        @NotNull(message = "Ticket category ID is required")
        UUID ticketCategoryId,

        @Min(value = 1, message = "Minimum booking quantity is 1")
        @Max(value = 5, message = "Maximum 5 tickets allowed per booking")
        int quantity
) {}