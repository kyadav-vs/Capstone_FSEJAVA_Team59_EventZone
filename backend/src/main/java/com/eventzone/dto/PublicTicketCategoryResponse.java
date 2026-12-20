package com.eventzone.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** A ticket option as attendees see it: no booking or revenue totals. */
public record PublicTicketCategoryResponse(UUID id, String name, BigDecimal price, int totalSeats, int availableSeats) {
}
