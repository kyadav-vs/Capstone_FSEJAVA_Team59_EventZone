package com.eventzone.service;

import java.util.List;

import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;

public interface BookingService {

	BookingResponse createBooking(String attendeeEmail, BookingRequest bookingRequest);

	List<BookingResponse> findMine(String attendeeEmail);

	void cancelBooking(String bookingRefNum, String attendeeEmail);
}
