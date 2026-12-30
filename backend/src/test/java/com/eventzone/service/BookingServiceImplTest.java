package com.eventzone.service;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.ErrorConstants.Code;
import com.eventzone.constants.ErrorConstants.Message;
import com.eventzone.constants.UserRole;
import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;
import com.eventzone.entity.Booking;
import com.eventzone.entity.Event;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.TicketCategoryRepository;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

	private static final String EMAIL = "attendee@test.com";
	private static final String REF = "EVZ-20261229-ABCDEF123456";

	@Mock private BookingRepository bookingRepository;
	@Mock private TicketCategoryRepository ticketCategoryRepository;
	@Mock private UserRepository userRepository;

	private BookingServiceImpl service;

	private User attendee;
	private Event event;
	private TicketCategory category;
	private final UUID categoryId = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		service = new BookingServiceImpl(bookingRepository, ticketCategoryRepository, userRepository);

		attendee = new User(EMAIL, "hash", "Attendee", UserRole.ATTENDEE);
		ReflectionTestUtils.setField(attendee, "id", UUID.randomUUID());

		event = new Event();
		event.setId(UUID.randomUUID());
		event.setTitle("Rock Night");
		event.setVenue("HICC Hyderabad");
		event.setEventDate(OffsetDateTime.now().plusDays(10));
		event.setCoverImageUrl("https://img.test/rock.png");

		category = new TicketCategory();
		category.setId(categoryId);
		category.setEvent(event);
		category.setName("VIP");
		category.setPrice(new BigDecimal("1499.00"));
		category.setTotalSeats(100);
		category.setAvailableSeats(10);
	}

	private static void assertApiError(Throwable thrown, HttpStatus status, String code, String message) {
		assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
			assertThat(ex.status()).isEqualTo(status);
			assertThat(ex.code()).isEqualTo(code);
			if (message != null) {
				assertThat(ex.getMessage()).isEqualTo(message);
			}
		});
	}

	private Booking booking(int quantity) {
		Booking booking = new Booking(attendee, category, REF, quantity);
		ReflectionTestUtils.setField(booking, "id", UUID.randomUUID());
		ReflectionTestUtils.setField(booking, "createdAt", Instant.now());
		return booking;
	}

	// ------------------------------------------------------------------ createBooking

	@Nested
	class CreateBooking {

		@Test
		void reservesSeatsSavesBookingAndReturnsResponse() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));
			when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> {
				Booking b = inv.getArgument(0);
				ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
				ReflectionTestUtils.setField(b, "createdAt", Instant.now());
				return b;
			});

			BookingResponse response = service.createBooking(EMAIL, new BookingRequest(categoryId, 3));

			assertThat(category.getAvailableSeats()).isEqualTo(7);

			ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
			verify(bookingRepository).saveAndFlush(saved.capture());
			assertThat(saved.getValue().getUser()).isSameAs(attendee);
			assertThat(saved.getValue().getTicketCategory()).isSameAs(category);
			assertThat(saved.getValue().getQuantity()).isEqualTo(3);
			assertThat(saved.getValue().getStatus()).isEqualTo(BookingStatus.CONFIRMED);

			assertThat(response.id()).isNotNull();
			assertThat(response.quantity()).isEqualTo(3);
			assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
			assertThat(response.ticketCategoryId()).isEqualTo(categoryId);
			assertThat(response.ticketCategoryName()).isEqualTo("VIP");
			assertThat(response.unitPrice()).isEqualByComparingTo("1499.00");
			assertThat(response.eventId()).isEqualTo(event.getId());
			assertThat(response.eventTitle()).isEqualTo("Rock Night");
			assertThat(response.venue()).isEqualTo("HICC Hyderabad");
			assertThat(response.coverImageUrl()).isEqualTo("https://img.test/rock.png");
		}

		@Test
		void generatesBookingReferenceWithPrefixTodayAndRandomCode() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));
			when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

			BookingResponse response = service.createBooking(EMAIL, new BookingRequest(categoryId, 1));

			String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
			assertThat(response.bookRefNum()).matches("EVZ-" + today + "-[0-9A-F]{12}");
		}

		@Test
		void allowsBookingAllRemainingSeats() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));
			when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

			service.createBooking(EMAIL, new BookingRequest(categoryId, 10));

			assertThat(category.getAvailableSeats()).isZero();
		}

		@Test
		void rejectsMissingTicketCategoryIdWithoutTouchingRepositories() {
			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(null, 2)));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.VALIDATION_ERROR,
					Message.TICKET_CATEGORY_ID_REQUIRED);
			verifyNoInteractions(userRepository, ticketCategoryRepository, bookingRepository);
		}

		@Test
		void rejectsZeroQuantity() {
			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 0)));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.INVALID_BOOKING_QUANTITY,
					Message.INVALID_BOOKING_QUANTITY);
			verifyNoInteractions(userRepository, ticketCategoryRepository, bookingRepository);
		}

		@Test
		void rejectsNegativeQuantity() {
			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, -1)));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.INVALID_BOOKING_QUANTITY,
					Message.INVALID_BOOKING_QUANTITY);
		}

		@Test
		void returnsNotFoundWhenUserDoesNotExist() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 1)));

			assertApiError(thrown, HttpStatus.NOT_FOUND, Code.USER_NOT_FOUND, Message.USER_NOT_FOUND);
			verifyNoInteractions(ticketCategoryRepository, bookingRepository);
		}

		@Test
		void returnsNotFoundWhenTicketCategoryDoesNotExist() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.empty());

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 1)));

			assertApiError(thrown, HttpStatus.NOT_FOUND, Code.TICKET_CATEGORY_NOT_FOUND,
					Message.TICKET_CATEGORY_NOT_FOUND);
			verifyNoInteractions(bookingRepository);
		}

		@Test
		void returnsConflictWhenNotEnoughSeatsAndLeavesSeatsUnchanged() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 11)));

			assertApiError(thrown, HttpStatus.CONFLICT, Code.INSUFFICIENT_SEATS, null);
			assertThat(category.getAvailableSeats()).isEqualTo(10);
			verify(bookingRepository, never()).saveAndFlush(any());
		}

		@Test
		void mapsLockFailureToServiceUnavailable() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId))
					.thenThrow(new PessimisticLockingFailureException("lock timeout"));

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 1)));

			assertApiError(thrown, HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
					Message.DATABASE_LOCK_ERROR);
		}

		@Test
		void mapsLockSubclassToServiceUnavailable() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId))
					.thenThrow(new CannotAcquireLockException("busy"));

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 1)));

			assertApiError(thrown, HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
					Message.DATABASE_LOCK_ERROR);
		}

		@Test
		void mapsOtherDataAccessErrorOnSaveToInternalServerError() {
			when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(attendee));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));
			when(bookingRepository.saveAndFlush(any(Booking.class)))
					.thenThrow(new DataIntegrityViolationException("duplicate booking_ref"));

			Throwable thrown = catchThrowable(() -> service.createBooking(EMAIL, new BookingRequest(categoryId, 1)));

			assertApiError(thrown, HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CREATION_FAILED,
					Message.BOOKING_CREATION_FAILED);
		}
	}

	// ------------------------------------------------------------------ findMine

	@Nested
	class FindMine {

		@Test
		void mapsEveryBookingOfTheUserInRepositoryOrder() {
			Booking first = booking(2);
			Booking second = booking(1);
			second.cancel();
			when(bookingRepository.findBookingsByEmail(EMAIL)).thenReturn(List.of(first, second));

			List<BookingResponse> result = service.findMine(EMAIL);

			assertThat(result).extracting(BookingResponse::id).containsExactly(first.getId(), second.getId());
			assertThat(result).extracting(BookingResponse::status)
					.containsExactly(BookingStatus.CONFIRMED, BookingStatus.CANCELLED);
			assertThat(result.get(0).eventTitle()).isEqualTo("Rock Night");
		}

		@Test
		void returnsEmptyListWhenUserHasNoBookings() {
			when(bookingRepository.findBookingsByEmail(EMAIL)).thenReturn(List.of());

			assertThat(service.findMine(EMAIL)).isEmpty();
		}

		@Test
		void mapsDataAccessErrorToInternalServerError() {
			when(bookingRepository.findBookingsByEmail(EMAIL)).thenThrow(new QueryTimeoutException("timeout"));

			Throwable thrown = catchThrowable(() -> service.findMine(EMAIL));

			assertApiError(thrown, HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_FETCH_FAILED,
					Message.BOOKING_FETCH_FAILED);
		}
	}

	// ------------------------------------------------------------------ cancelBooking

	@Nested
	class CancelBooking {

		@Test
		void cancelsConfirmedBookingAndReleasesSeats() {
			Booking booking = booking(3);
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL))
					.thenReturn(Optional.of(booking));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));

			service.cancelBooking(REF, EMAIL);

			assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
			assertThat(category.getAvailableSeats()).isEqualTo(13);
			verify(bookingRepository).flush();
		}

		@Test
		void isIdempotentForAlreadyCancelledBooking() {
			Booking booking = booking(3);
			booking.cancel();
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL))
					.thenReturn(Optional.of(booking));

			service.cancelBooking(REF, EMAIL);

			assertThat(category.getAvailableSeats()).isEqualTo(10);
			verifyNoInteractions(ticketCategoryRepository);
			verify(bookingRepository, never()).flush();
		}

		@Test
		void returnsNotFoundWhenBookingMissingOrOwnedBySomeoneElse() {
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL)).thenReturn(Optional.empty());

			Throwable thrown = catchThrowable(() -> service.cancelBooking(REF, EMAIL));

			assertApiError(thrown, HttpStatus.NOT_FOUND, Code.BOOKING_NOT_FOUND, Message.BOOKING_NOT_FOUND);
			verifyNoInteractions(ticketCategoryRepository);
		}

		@Test
		void returnsInternalErrorWhenBookingsTicketCategoryIsMissing() {
			Booking booking = booking(3);
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL))
					.thenReturn(Optional.of(booking));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.empty());

			Throwable thrown = catchThrowable(() -> service.cancelBooking(REF, EMAIL));

			assertApiError(thrown, HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CATEGORY_MISSING,
					Message.BOOKING_CATEGORY_MISSING);
			assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
		}

		@Test
		void mapsLockFailureToServiceUnavailable() {
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL))
					.thenThrow(new PessimisticLockingFailureException("lock timeout"));

			Throwable thrown = catchThrowable(() -> service.cancelBooking(REF, EMAIL));

			assertApiError(thrown, HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
					Message.DATABASE_LOCK_ERROR);
		}

		@Test
		void mapsOtherDataAccessErrorOnFlushToInternalServerError() {
			Booking booking = booking(3);
			when(bookingRepository.findByBookingRefAndUser_EmailIgnoreCase(REF, EMAIL))
					.thenReturn(Optional.of(booking));
			when(ticketCategoryRepository.findForUpdate(categoryId)).thenReturn(Optional.of(category));
			org.mockito.Mockito.doThrow(new DataIntegrityViolationException("check constraint"))
					.when(bookingRepository).flush();

			Throwable thrown = catchThrowable(() -> service.cancelBooking(REF, EMAIL));

			assertApiError(thrown, HttpStatus.INTERNAL_SERVER_ERROR, Code.BOOKING_CANCELLATION_FAILED,
					Message.BOOKING_CANCELLATION_FAILED);
		}
	}
}
