package com.eventzone.entity;

/** Allowed values of {@link Booking#getStatus()}. */
public final class BookingStatus {

    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";

    private BookingStatus() {
    }
}
