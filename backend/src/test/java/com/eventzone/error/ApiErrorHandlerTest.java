package com.eventzone.error;

import com.eventzone.exception.BadRequestException;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.ResourceNotFoundException;
import com.eventzone.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiErrorHandlerTest {

    private static final String PATH = "/api/test";

    private ApiErrorHandler handler;
    private MockHttpServletRequest request;
    private ServletWebRequest webRequest;

    @BeforeEach
    void setUp() {
        handler = new ApiErrorHandler();
        request = new MockHttpServletRequest("POST", PATH);
        webRequest = new ServletWebRequest(request, new MockHttpServletResponse());
    }

    private static void assertError(ResponseEntity<?> response, HttpStatus status, String code, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isInstanceOfSatisfying(ApiError.class, body -> {
            assertThat(body.path()).isEqualTo(PATH);
            assertThat(body.error()).isEqualTo(code);
            assertThat(body.message()).isEqualTo(message);
            assertThat(body.timestamp()).isNotNull();
        });
    }

    /** Used only to build a MethodParameter for MethodArgumentNotValidException. */
    @SuppressWarnings("unused")
    private void target(String body) {
    }

    private static MethodArgumentNotValidException validationError(FieldError... errors) throws Exception {
        MethodParameter parameter = new MethodParameter(
                ApiErrorHandlerTest.class.getDeclaredMethod("target", String.class), 0);
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        for (FieldError error : errors) {
            result.addError(error);
        }
        return new MethodArgumentNotValidException(parameter, result);
    }

    // ---------- @ExceptionHandler methods ----------

    @Test
    void businessErrorUsesStatusCodeAndMessageOfApiException() {
        assertError(handler.businessError(new ApiException(HttpStatus.CONFLICT, "SOME_CODE", "Some message"), request),
                HttpStatus.CONFLICT, "SOME_CODE", "Some message");
    }

    @Test
    void notFoundIs404() {
        assertError(handler.notFound(new ResourceNotFoundException("Gone"), request),
                HttpStatus.NOT_FOUND, "NOT_FOUND", "Gone");
    }

    @Test
    void badRequestIs400() {
        assertError(handler.badRequest(new BadRequestException("Bad"), request),
                HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Bad");
    }

    @Test
    void unauthorizedIs401() {
        assertError(handler.unauthorized(new UnauthorizedException("Login required"), request),
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Login required");
    }

    @Test
    void deactivatedAccountIs403() {
        assertError(handler.accountDeactivated(request), HttpStatus.FORBIDDEN, "ACCOUNT_DEACTIVATED",
                "Your account has been deactivated. Please contact the admin.");
    }

    @Test
    void forbiddenIs403() {
        assertError(handler.forbidden(new ForbiddenException("Not yours"), request),
                HttpStatus.FORBIDDEN, "FORBIDDEN", "Not yours");
    }

    @Test
    void conflictIs409() {
        assertError(handler.conflict(new ConflictException("Duplicate"), request),
                HttpStatus.CONFLICT, "CONFLICT", "Duplicate");
    }

    @Test
    void invalidCredentialsIs401WithGenericMessage() {
        assertError(handler.invalidCredentials(request), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Invalid email or password");
    }

    @Test
    void accessDeniedIs403() {
        assertError(handler.accessDenied(request), HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You do not have permission to do this");
    }

    @Test
    void unexpectedErrorIs500WithoutLeakingDetails() {
        assertError(handler.unexpectedError(new IllegalStateException("secret detail"), request),
                HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    // ---------- Spring MVC errors (handleExceptionInternal) ----------

    @Test
    void validationErrorListsDistinctFieldErrorsSorted() throws Exception {
        MethodArgumentNotValidException ex = validationError(
                new FieldError("request", "name", "must not be blank"),
                new FieldError("request", "email", "must be a well-formed email address"),
                new FieldError("request", "name", "must not be blank"));

        ResponseEntity<Object> response = handler.handleExceptionInternal(ex, null, new HttpHeaders(),
                HttpStatus.BAD_REQUEST, webRequest);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "email: must be a well-formed email address, name: must not be blank");
    }

    @Test
    void validationErrorWithoutFieldErrorsSaysInvalidRequest() throws Exception {
        ResponseEntity<Object> response = handler.handleExceptionInternal(validationError(), null, new HttpHeaders(),
                HttpStatus.BAD_REQUEST, webRequest);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid request");
    }

    @Test
    void unreadableBodyIsInvalidRequest() {
        var ex = new HttpMessageNotReadableException("bad json", new MockHttpInputMessage(new byte[0]));

        ResponseEntity<Object> response = handler.handleExceptionInternal(ex, null, new HttpHeaders(),
                HttpStatus.BAD_REQUEST, webRequest);

        assertError(response, HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                "Request body is missing or contains invalid JSON");
    }

    @Test
    void invalidMethodParametersAreValidationError() {
        HandlerMethodValidationException ex = mock(HandlerMethodValidationException.class);
        when(ex.isForReturnValue()).thenReturn(false);

        ResponseEntity<Object> response = handler.handleExceptionInternal(ex, null, new HttpHeaders(),
                HttpStatus.BAD_REQUEST, webRequest);

        assertError(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request parameters are invalid");
    }

    @Test
    void invalidReturnValueFallsBackToDefaultErrorForStatus() {
        HandlerMethodValidationException ex = mock(HandlerMethodValidationException.class);
        when(ex.isForReturnValue()).thenReturn(true);

        ResponseEntity<Object> response = handler.handleExceptionInternal(ex, null, new HttpHeaders(),
                HttpStatus.INTERNAL_SERVER_ERROR, webRequest);

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    @Test
    void otherClientErrorUsesDefaultErrorForStatus() {
        var ex = new HttpRequestMethodNotSupportedException("PATCH");

        ResponseEntity<Object> response = handler.handleExceptionInternal(ex, null, new HttpHeaders(),
                HttpStatus.METHOD_NOT_ALLOWED, webRequest);

        assertError(response, HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "HTTP method is not allowed");
    }

    @Test
    void otherServerErrorUsesDefaultErrorForStatus() {
        ResponseEntity<Object> response = handler.handleExceptionInternal(new AsyncRequestTimeoutException(), null,
                new HttpHeaders(), HttpStatus.SERVICE_UNAVAILABLE, webRequest);

        assertError(response, HttpStatus.SERVICE_UNAVAILABLE, "INTERNAL_ERROR", "An unexpected error occurred");
    }

    // ---------- defaultError ----------

    @ParameterizedTest
    @CsvSource({
            "400, INVALID_REQUEST, Invalid request",
            "401, UNAUTHORIZED, Authentication is required",
            "403, FORBIDDEN, Access is denied",
            "404, NOT_FOUND, Resource was not found",
            "405, METHOD_NOT_ALLOWED, HTTP method is not allowed",
            "415, UNSUPPORTED_MEDIA_TYPE, Unsupported content type",
            "500, INTERNAL_ERROR, An unexpected error occurred",
            "503, INTERNAL_ERROR, An unexpected error occurred",
            "418, REQUEST_ERROR, Request could not be processed",
            "409, REQUEST_ERROR, Request could not be processed"
    })
    void defaultErrorMapsEveryStatus(int status, String code, String message) {
        ApiError error = ApiErrorHandler.defaultError(PATH, status);

        assertThat(error.path()).isEqualTo(PATH);
        assertThat(error.error()).isEqualTo(code);
        assertThat(error.message()).isEqualTo(message);
    }
}
