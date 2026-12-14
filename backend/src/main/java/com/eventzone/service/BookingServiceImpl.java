package com.eventzone.service;

import com.eventzone.constants.BookingStatus;
import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;
import com.eventzone.entity.Booking;
import com.eventzone.entity.TicketCategory;
import com.eventzone.error.ApiException;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.TicketCategoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BookingServiceImpl implements BookingService {
	
	private final BookingRepository bookings;
	private final TicketCategoryRepository categories;

	BookingServiceImpl(BookingRepository bookings, TicketCategoryRepository categories) {
		this.bookings = bookings;
		this.categories = categories;
	}

	@Override
	@Transactional
	public BookingResponse createBooking(String attendeeEmail, BookingRequest bookingRequest) {
		TicketCategory category = categories.findForUpdate(bookingRequest.ticketCategoryId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TICKET_CATEGORY_NOT_FOUND",
						"Ticket category was not found"));
		category.reserve(bookingRequest.quantity());
		Booking booking = new Booking(attendeeEmail, bookingRequest.ticketCategoryId(), bookingRequest.quantity(),
				category.getPrice(), Instant.now().truncatedTo(ChronoUnit.MICROS));
		return BookingResponse.from(bookings.save(booking));
	}

	@Override
	@Transactional(readOnly = true)
	public List<BookingResponse> findMine(String attendeeEmail) {
		return bookings.findByAttendeeEmailOrderByCreatedAtDescIdDesc(attendeeEmail).stream().map(BookingResponse::from)
				.toList();
	}

	@Override
	@Transactional
	public void cancelBooking(String attendeeEmail, Long id) {
		Booking booking = bookings.findOwnedBookingForUpdate(id, attendeeEmail).orElseThrow(
				() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking was not found"));
		if (booking.getStatus() == BookingStatus.CANCELLED) {
			return;
		}
		TicketCategory category = categories.findForUpdate(booking.getTicketCategoryId())
				.orElseThrow(() -> new IllegalStateException("Booking references a missing ticket category"));
		category.release(booking.getQuantity());
		booking.cancel();
	}
}
