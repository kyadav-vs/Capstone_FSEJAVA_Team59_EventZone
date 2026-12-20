package com.eventzone.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.eventzone.constants.BookingStatus;
import com.eventzone.entity.Booking;

public record BookingResponse(
        UUID id,
        String bookRefNum,
        UUID ticketCategoryId,
        String ticketCategoryName,
        int quantity,
        BigDecimal unitPrice,
        BookingStatus status,
        Instant createdAt,
        UUID eventId,
        String eventTitle,
        OffsetDateTime eventDate,
        String venue,
        String coverImageUrl) {

    public static BookingResponse from(Booking booking) {

        var ticketCategory = booking.getTicketCategory();
        // The attendee's My Bookings page needs the event to show the booking and to split upcoming / past.
        var event = ticketCategory.getEvent();

        return new BookingResponse(
                booking.getId(),
                booking.getBookingRef(),
                ticketCategory.getId(),
                ticketCategory.getName(),
                booking.getQuantity(),
                ticketCategory.getPrice(),
                booking.getStatus(),
                booking.getCreatedAt(),
                event.getId(),
                event.getTitle(),
                event.getEventDate(),
                event.getVenue(),
                event.getCoverImageUrl()
        );
    }
}