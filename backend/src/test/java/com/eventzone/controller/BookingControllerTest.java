package com.eventzone.controller;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.ErrorConstants.Code;
import com.eventzone.constants.ErrorConstants.Message;
import com.eventzone.dto.BookingRequest;
import com.eventzone.dto.BookingResponse;
import com.eventzone.error.ApiException;
import com.eventzone.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for {@link BookingController}: real security filter chain, validation and error handlers,
 * with {@link BookingService} mocked. Runs on the in-memory H2 "test" profile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingControllerTest {

	private static final String EMAIL = "attendee@test.com";
	private static final String REF = "EVZ-20261229-ABCDEF123456";

	@Autowired private MockMvc mvc;
	@MockitoBean private BookingService bookingService;

	private final UUID categoryId = UUID.randomUUID();

	private static RequestPostProcessor attendee() {
		return jwt().jwt(token -> token.subject(EMAIL)).authorities(new SimpleGrantedAuthority("ROLE_ATTENDEE"));
	}

	private static String bookingJson(Object categoryId, int quantity) {
		String id = categoryId == null ? "null" : "\"" + categoryId + "\"";
		return "{\"ticketCategoryId\":" + id + ",\"quantity\":" + quantity + "}";
	}

	private BookingResponse response(String ref, int quantity, BookingStatus status) {
		return new BookingResponse(UUID.randomUUID(), ref, categoryId, "VIP", quantity, new BigDecimal("1499.00"),
				status, Instant.parse("2026-12-29T10:00:00Z"), UUID.randomUUID(), "Rock Night",
				OffsetDateTime.parse("2027-01-15T19:30:00+05:30"), "HICC Hyderabad", "https://img.test/rock.png");
	}

	// ------------------------------------------------------------------ create

	@Test
	void createReturns201WithBookingForCurrentUser() throws Exception {
		when(bookingService.createBooking(eq(EMAIL), any())).thenReturn(response(REF, 2, BookingStatus.CONFIRMED));

		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 2)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.bookRefNum").value(REF))
				.andExpect(jsonPath("$.quantity").value(2))
				.andExpect(jsonPath("$.status").value("CONFIRMED"))
				.andExpect(jsonPath("$.ticketCategoryId").value(categoryId.toString()))
				.andExpect(jsonPath("$.ticketCategoryName").value("VIP"))
				.andExpect(jsonPath("$.unitPrice").value(1499.00))
				.andExpect(jsonPath("$.eventTitle").value("Rock Night"))
				.andExpect(jsonPath("$.venue").value("HICC Hyderabad"));

		verify(bookingService).createBooking(EMAIL, new BookingRequest(categoryId, 2));
	}

	@Test
	void createRequiresAuthentication() throws Exception {
		mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 1)))
				.andExpect(status().isUnauthorized());

		verifyNoInteractions(bookingService);
	}

	@Test
	void createRejectsMissingTicketCategoryIdWith400() throws Exception {
		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(null, 1)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("ticketCategoryId")));

		verifyNoInteractions(bookingService);
	}

	@Test
	void createRejectsQuantityBelowOneWith400() throws Exception {
		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 0)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("quantity")));

		verifyNoInteractions(bookingService);
	}

	@Test
	void createRejectsQuantityAboveFiveWith400() throws Exception {
		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 6)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Maximum 5 tickets")));

		verifyNoInteractions(bookingService);
	}

	@Test
	void createAcceptsMaximumQuantityOfFive() throws Exception {
		when(bookingService.createBooking(eq(EMAIL), any())).thenReturn(response(REF, 5, BookingStatus.CONFIRMED));

		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 5)))
				.andExpect(status().isCreated());
	}

	@Test
	void createRejectsNonUuidTicketCategoryIdWith400() throws Exception {
		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson("not-a-uuid", 1)))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(bookingService);
	}

	@Test
	void createReturns409WhenSeatsAreInsufficient() throws Exception {
		when(bookingService.createBooking(anyString(), any())).thenThrow(new ApiException(HttpStatus.CONFLICT,
				Code.INSUFFICIENT_SEATS, Message.INSUFFICIENT_SEATS));

		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 3)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value(Code.INSUFFICIENT_SEATS))
				.andExpect(jsonPath("$.path").value("/api/bookings"));
	}

	@Test
	void createReturns404WhenTicketCategoryNotFound() throws Exception {
		when(bookingService.createBooking(anyString(), any())).thenThrow(new ApiException(HttpStatus.NOT_FOUND,
				Code.TICKET_CATEGORY_NOT_FOUND, Message.TICKET_CATEGORY_NOT_FOUND));

		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 1)))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value(Code.TICKET_CATEGORY_NOT_FOUND))
				.andExpect(jsonPath("$.message").value(Message.TICKET_CATEGORY_NOT_FOUND));
	}

	@Test
	void createReturns503WhenDatabaseIsLocked() throws Exception {
		when(bookingService.createBooking(anyString(), any())).thenThrow(new ApiException(
				HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR, Message.DATABASE_LOCK_ERROR));

		mvc.perform(post("/api/bookings").with(attendee())
						.contentType(MediaType.APPLICATION_JSON).content(bookingJson(categoryId, 1)))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.error").value(Code.DATABASE_LOCK_ERROR));
	}

	// ------------------------------------------------------------------ mine

	@Test
	void mineReturnsCurrentUsersBookings() throws Exception {
		when(bookingService.findMine(EMAIL)).thenReturn(List.of(response(REF, 2, BookingStatus.CONFIRMED),
				response("EVZ-20261201-000000000000", 1, BookingStatus.CANCELLED)));

		mvc.perform(get("/api/bookings/mine").with(attendee()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].bookRefNum").value(REF))
				.andExpect(jsonPath("$[0].status").value("CONFIRMED"))
				.andExpect(jsonPath("$[1].status").value("CANCELLED"));

		verify(bookingService).findMine(EMAIL);
	}

	@Test
	void mineReturnsEmptyArrayWhenUserHasNoBookings() throws Exception {
		when(bookingService.findMine(EMAIL)).thenReturn(List.of());

		mvc.perform(get("/api/bookings/mine").with(attendee()))
				.andExpect(status().isOk())
				.andExpect(content().json("[]"));
	}

	@Test
	void mineRequiresAuthentication() throws Exception {
		mvc.perform(get("/api/bookings/mine")).andExpect(status().isUnauthorized());

		verifyNoInteractions(bookingService);
	}

	@Test
	void mineReturns500WhenFetchFails() throws Exception {
		when(bookingService.findMine(EMAIL)).thenThrow(new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
				Code.BOOKING_FETCH_FAILED, Message.BOOKING_FETCH_FAILED));

		mvc.perform(get("/api/bookings/mine").with(attendee()))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.error").value(Code.BOOKING_FETCH_FAILED));
	}

	// ------------------------------------------------------------------ cancel

	@Test
	void cancelReturns204AndPassesRefAndCurrentUser() throws Exception {
		mvc.perform(put("/api/bookings/{ref}/cancel", REF).with(attendee()))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		verify(bookingService).cancelBooking(REF, EMAIL);
	}

	@Test
	void cancelRequiresAuthentication() throws Exception {
		mvc.perform(put("/api/bookings/{ref}/cancel", REF)).andExpect(status().isUnauthorized());

		verifyNoInteractions(bookingService);
	}

	@Test
	void cancelReturns404WhenBookingNotFoundForUser() throws Exception {
		doThrow(new ApiException(HttpStatus.NOT_FOUND, Code.BOOKING_NOT_FOUND, Message.BOOKING_NOT_FOUND))
				.when(bookingService).cancelBooking(REF, EMAIL);

		mvc.perform(put("/api/bookings/{ref}/cancel", REF).with(attendee()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").value(Code.BOOKING_NOT_FOUND))
				.andExpect(jsonPath("$.path").value("/api/bookings/" + REF + "/cancel"));
	}

	@Test
	void cancelReturns503WhenDatabaseIsLocked() throws Exception {
		doThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE, Code.DATABASE_LOCK_ERROR,
				Message.DATABASE_LOCK_ERROR)).when(bookingService).cancelBooking(REF, EMAIL);

		mvc.perform(put("/api/bookings/{ref}/cancel", REF).with(attendee()))
				.andExpect(status().isServiceUnavailable());
	}

	@Test
	void cancelOnlyAcceptsPut() throws Exception {
		mvc.perform(post("/api/bookings/{ref}/cancel", REF).with(attendee()))
				.andExpect(status().is4xxClientError());

		verifyNoInteractions(bookingService);
	}
}
