package com.eventzone.constants;

public final class ErrorConstants {

	private ErrorConstants() {
		// Prevent instantiation
	}

	public static final class Code {

		private Code() {
		}

		// Registration errors
		public static final String EMAIL_ALREADY_REGISTERED = "EMAIL_ALREADY_REGISTERED";
		public static final String DATA_INTEGRITY_VIOLATION = "DATA_INTEGRITY_VIOLATION";
		public static final String VALIDATION_ERROR = "VALIDATION_ERROR";

		// Authentication errors
		public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
		public static final String WRONG_ROLE = "WRONG_ROLE";
		public static final String INVALID_TOKEN = "INVALID_TOKEN";

		// Booking errors
		public static final String BOOKING_NOT_FOUND = "BOOKING_NOT_FOUND";
		public static final String TICKET_CATEGORY_NOT_FOUND = "TICKET_CATEGORY_NOT_FOUND";
		public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
		public static final String INSUFFICIENT_SEATS = "INSUFFICIENT_SEATS";
		public static final String INVALID_BOOKING_QUANTITY = "INVALID_BOOKING_QUANTITY";
		public static final String BOOKING_CATEGORY_MISSING = "BOOKING_CATEGORY_MISSING";

		// Booking database errors
		public static final String BOOKING_CREATION_FAILED = "BOOKING_CREATION_FAILED";
		public static final String BOOKING_FETCH_FAILED = "BOOKING_FETCH_FAILED";
		public static final String BOOKING_CANCELLATION_FAILED = "BOOKING_CANCELLATION_FAILED";
		public static final String DATABASE_LOCK_ERROR = "DATABASE_LOCK_ERROR";
	}

	public static final class Message {

		private Message() {
		}

		// Registration errors
		public static final String EMAIL_ALREADY_REGISTERED = "Email is already registered";
		public static final String DATA_INTEGRITY_VIOLATION = "Unable to register the user due to a data integrity constraint violation.";
		public static final String PASSWORD_LENGTH_EXCEEDED = "Password must not exceed 72 UTF-8 bytes";

		// Authentication errors
		public static final String INVALID_CREDENTIALS = "Invalid credentials";
		public static final String WRONG_ROLE = "Please select the correct role.";
		public static final String INVALID_TOKEN = "Invalid authentication token.";

		// Booking errors
		public static final String BOOKING_NOT_FOUND = "Booking was not found.";
		public static final String TICKET_CATEGORY_NOT_FOUND = "Ticket category was not found.";
		public static final String USER_NOT_FOUND = "User was not found.";
		public static final String INSUFFICIENT_SEATS = "Insufficient seats available for the selected ticket category.";
		public static final String INVALID_BOOKING_QUANTITY = "Booking quantity must be greater than zero.";
		public static final String BOOKING_CATEGORY_MISSING = "Booking references a missing ticket category.";
		public static final String TICKET_CATEGORY_ID_REQUIRED = "Ticket category ID is required.";

		// Booking database error messages
		public static final String BOOKING_CREATION_FAILED = "Unable to create the booking. Please check your bookings before retrying.";
		public static final String BOOKING_FETCH_FAILED = "Unable to retrieve your bookings. Please try again later.";
		public static final String BOOKING_CANCELLATION_FAILED = "Unable to cancel the booking. Please try again later.";
		public static final String DATABASE_LOCK_ERROR = "The requested resource is temporarily busy. Please try again.";
	}
}