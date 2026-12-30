package com.eventzone.exception;

import com.eventzone.error.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Calls the handler methods directly. At runtime ApiErrorHandler handles these exceptions first,
 * so these handlers are not reached through MockMvc.
 */
class GlobalExceptionHandlerTest {

    private static final String PATH = "/api/things";

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", PATH);

    private static void assertError(ResponseEntity<ApiError> response, HttpStatus status, String code,
            String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.path()).isEqualTo(PATH);
        assertThat(body.error()).isEqualTo(code);
        assertThat(body.message()).isEqualTo(message);
        assertThat(body.timestamp()).isNotNull();
    }

    @SuppressWarnings("unused")
    private void target(String body) {
    }

    @Test
    void notFound() {
        assertError(handler.handleNotFound(new ResourceNotFoundException("Event not found"), request),
                HttpStatus.NOT_FOUND, "NOT_FOUND", "Event not found");
    }

    @Test
    void unknownRoute() {
        assertError(handler.handleNoRoute(mock(NoResourceFoundException.class), request),
                HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found");
    }

    @Test
    void badRequest() {
        assertError(handler.handleBadRequest(new BadRequestException("Bad input"), request),
                HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Bad input");
    }

    @Test
    void unauthorized() {
        assertError(handler.handleUnauthorized(new UnauthorizedException("Login required"), request),
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Login required");
    }

    @Test
    void forbidden() {
        assertError(handler.handleForbidden(new ForbiddenException("Not allowed"), request),
                HttpStatus.FORBIDDEN, "FORBIDDEN", "Not allowed");
    }

    @Test
    void conflict() {
        assertError(handler.handleConflict(new ConflictException("Already exists"), request),
                HttpStatus.CONFLICT, "CONFLICT", "Already exists");
    }

    @Test
    void dataIntegrityViolationHidesDatabaseDetails() {
        var ex = new DataIntegrityViolationException("could not execute",
                new RuntimeException("duplicate key value violates unique constraint"));

        assertError(handler.handleDataIntegrity(ex, request), HttpStatus.CONFLICT, "CONFLICT",
                "The change conflicts with existing data");
    }

    @Test
    void validationJoinsFieldErrors() throws Exception {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("target", String.class), 0);
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "request");
        result.addError(new FieldError("request", "title", "must not be blank"));
        result.addError(new FieldError("request", "venue", "size must be between 0 and 255"));

        assertError(handler.handleValidation(new MethodArgumentNotValidException(parameter, result), request),
                HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "title: must not be blank, venue: size must be between 0 and 255");
    }

    @Test
    void unreadableRequest() {
        var ex = new HttpMessageNotReadableException("bad json", new MockHttpInputMessage(new byte[0]));

        assertError(handler.handleUnreadable(ex, request), HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid request");
    }

    @Test
    void anythingElseIs500() {
        assertError(handler.handleOther(new IllegalStateException("boom"), request),
                HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong");
    }
}
