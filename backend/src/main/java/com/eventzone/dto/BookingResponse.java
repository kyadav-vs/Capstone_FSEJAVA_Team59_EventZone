package com.eventzone.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.eventzone.constants.BookingStatus;
import com.eventzone.entity.Booking;

public record BookingResponse(Long id, UUID ticketCategoryId, int quantity, BigDecimal unitPrice, BookingStatus status,
		Instant createdAt) {
	
	public static BookingResponse from(Booking booking) {
		return new BookingResponse(booking.getId(), booking.getTicketCategoryId(), booking.getQuantity(),
				booking.getUnitPrice(), booking.getStatus(), booking.getCreatedAt());
	}
}
