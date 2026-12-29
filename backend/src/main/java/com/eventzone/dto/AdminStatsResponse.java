package com.eventzone.dto;

/** GET /api/admin/stats: numbers for the admin dashboard cards. */
public record AdminStatsResponse(
        long totalEvents,
        long activeEvents,
        long categories,
        long confirmedBookings,
        long users) {
}
