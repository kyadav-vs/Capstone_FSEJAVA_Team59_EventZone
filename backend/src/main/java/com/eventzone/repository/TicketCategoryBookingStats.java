package com.eventzone.repository;

import java.util.UUID;

/** Confirmed-booking totals for one ticket category (result of a group-by query). */
public interface TicketCategoryBookingStats {

    UUID getTicketCategoryId();

    long getBookingCount();

    long getTicketsBooked();
}
