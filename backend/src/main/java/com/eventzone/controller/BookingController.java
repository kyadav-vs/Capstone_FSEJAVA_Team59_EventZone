package com.eventzone.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;
import com.eventzone.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

	private final BookingService bookingService;

	BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public BookingResponse createBooking(@Valid @RequestBody BookingRequest bookingRequest,
			@AuthenticationPrincipal Jwt jwt) {
		return bookingService.createBooking(jwt.getSubject(), bookingRequest);
	}

	@GetMapping("/mine")
	public List<BookingResponse> mine(@AuthenticationPrincipal Jwt jwt) {
		return bookingService.findMine(jwt.getSubject());
	}

	@PutMapping("/{id}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancelBooking(@PathVariable("id") @Positive Long id, @AuthenticationPrincipal Jwt jwt) {
		bookingService.cancelBooking(jwt.getSubject(), id);
	}

}
