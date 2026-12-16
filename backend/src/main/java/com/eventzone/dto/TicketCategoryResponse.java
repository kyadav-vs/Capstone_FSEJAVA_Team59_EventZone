package com.eventzone.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * One ticket category as the organiser sees it, with booking totals.
 * bookingCount = confirmed bookings, ticketsBooked = seats in them, revenue = ticketsBooked x price.
 */
public record TicketCategoryResponse(
        UUID id,
        String name,
        BigDecimal price,
        int totalSeats,
        int availableSeats,
        long bookingCount,
        long ticketsBooked,
        BigDecimal revenue) {
}
