package com.eventzone.error;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ApiErrorControllerTest {

    private final ApiErrorController controller = new ApiErrorController();

    @Test
    void usesStatusAndOriginalPathFromServletErrorAttributes() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/error");
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 405);
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, "/api/events");

        ResponseEntity<ApiError> response = controller.error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody().path()).isEqualTo("/api/events");
        assertThat(response.getBody().error()).isEqualTo("METHOD_NOT_ALLOWED");
    }

    @Test
    void defaultsTo404AndRequestUriWhenAttributesAreMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/error");

        ResponseEntity<ApiError> response = controller.error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path()).isEqualTo("/error");
        assertThat(response.getBody().error()).isEqualTo("NOT_FOUND");
    }

    @Test
    void ignoresAttributesOfTheWrongType() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/error");
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, "500");
        request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, 42);

        ResponseEntity<ApiError> response = controller.error(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path()).isEqualTo("/error");
    }
}
