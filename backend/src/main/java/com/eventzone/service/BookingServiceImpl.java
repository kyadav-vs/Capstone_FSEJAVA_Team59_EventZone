package com.eventzone.service;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.ErrorConstants.Code;
import com.eventzone.constants.ErrorConstants.Message;
import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;
import com.eventzone.entity.Booking;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.TicketCategoryRepository;
import com.eventzone.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

	private static final String BOOKING_REF_PREFIX = "EVZ";
	private static final int BOOKING_REF_RANDOM_LENGTH = 12;

	private final BookingRepository bookingRepository;
	private final TicketCategoryRepository ticketCategoryRepository;
	private final UserRepository userRepository;

	@Override
	@Transactional
	public BookingResponse createBooking(String attendeeEmail, BookingRequest request) {
		log.debug("Processing booking request for ticket category: {}", request.ticketCategoryId());

		validateBookingRequest(request);

		try {
			User user = findUserByEmail(attendeeEmail);

			TicketCategory category = findTicketCategoryForUpdate(request.ticketCategoryId());
			category.reserve(request.quantity());
			Booking booking = new Booking(user, category, generateBookingRefNumber(), request.quantity());
			Booking savedBooking = bookingRepository.saveAndFlush(booking);
			BookingResponse response = BookingResponse.from(savedBooking);

			log.info("Booking processed. Booking ID: {}, Quantity: {}", savedBooking.getId(), request.quantity());
			return response;

		} catch (PessimisticLockingFailureException ex) {
			log.error("Failed to acquire lock for ticket category: {}", request.ticketCategoryId(), ex);

			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
					Message.DATABASE_LOCK_ERROR);

		} catch (DataAccessException ex) {
			log.error("Database error while creating booking for category: {}", request.ticketCategoryId(), ex);
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CREATION_FAILED,
					Message.BOOKING_CREATION_FAILED);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<BookingResponse> findMine(String attendeeEmail) {
		log.debug("Fetching bookings for the authenticated user");

		try {
			return bookingRepository.findBookingsByEmail(attendeeEmail).stream().map(BookingResponse::from).toList();

		} catch (DataAccessException ex) {
			log.error("Database error while fetching user bookings", ex);
			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_FETCH_FAILED,
					Message.BOOKING_FETCH_FAILED);
		}
	}

	@Override
	@Transactional
	public void cancelBooking(String bookingRefNum, String attendeeEmail) {
		log.debug("Processing booking cancellation request");

		try {
			Booking booking = findOwnedBookingForUpdate(bookingRefNum, attendeeEmail);

			if (BookingStatus.CANCELLED.equals(booking.getStatus())) {
				log.debug("Booking is already cancelled. Booking ID: {}", booking.getId());
				return;
			}

			TicketCategory category = findBookingCategoryForUpdate(booking);
			category.release(booking.getQuantity());

			booking.cancel();
			bookingRepository.flush();

			log.info("Booking cancellation processed. " + "Booking ID: {}, Seats released: {}", booking.getId(),
					booking.getQuantity());

		} catch (PessimisticLockingFailureException ex) {
			log.error("Failed to acquire database lock during " + "booking cancellation", ex);

			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
					Message.DATABASE_LOCK_ERROR);

		} catch (DataAccessException ex) {
			log.error("Database error while cancelling booking", ex);

			throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CANCELLATION_FAILED,
					Message.BOOKING_CANCELLATION_FAILED);
		}
	}

	private User findUserByEmail(String email) {
		return userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Code.USER_NOT_FOUND, Message.USER_NOT_FOUND));
	}

	private TicketCategory findTicketCategoryForUpdate(UUID categoryId) {
		return ticketCategoryRepository.findForUpdate(categoryId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, Code.TICKET_CATEGORY_NOT_FOUND,
						Message.TICKET_CATEGORY_NOT_FOUND));
	}

	private Booking findOwnedBookingForUpdate(String bookingRefNum, String attendeeEmail) {
		return bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(bookingRefNum, attendeeEmail).orElseThrow(
				() -> new ApiException(HttpStatus.NOT_FOUND, Code.BOOKING_NOT_FOUND, Message.BOOKING_NOT_FOUND));
	}

	private TicketCategory findBookingCategoryForUpdate(Booking booking) {
		UUID categoryId = booking.getTicketCategory().getId();

		return ticketCategoryRepository.findForUpdate(categoryId)
				.orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CATEGORY_MISSING,
						Message.BOOKING_CATEGORY_MISSING));
	}

	private void validateBookingRequest(BookingRequest request) {
		if (request.ticketCategoryId() == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Code.VALIDATION_ERROR, Message.TICKET_CATEGORY_ID_REQUIRED);
		}

		if (request.quantity() <= 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, Code.INVALID_BOOKING_QUANTITY,
					Message.INVALID_BOOKING_QUANTITY);
		}
	}

	private String generateBookingRefNumber() {
		String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);

		String randomCode = UUID.randomUUID().toString().replace("-", "").substring(0, BOOKING_REF_RANDOM_LENGTH)
				.toUpperCase(Locale.ROOT);

		return String.join("-", BOOKING_REF_PREFIX, date, randomCode);
	}
}