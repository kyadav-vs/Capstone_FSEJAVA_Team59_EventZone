package com.eventzone.error;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.eventzone.exception.BadRequestException;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.UnauthorizedException;
import com.eventzone.exception.ResourceNotFoundException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.stream.Collectors;

@RestControllerAdvice
class ApiErrorHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiErrorHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> businessError(ApiException exception, HttpServletRequest request) {
        return ResponseEntity.status(exception.status())
                .body(ApiError.of(request.getRequestURI(), exception.code(), exception.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ApiError> notFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiError.of(request.getRequestURI(), "NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(BadRequestException.class)
    ResponseEntity<ApiError> badRequest(BadRequestException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of(request.getRequestURI(), "BAD_REQUEST", exception.getMessage()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    ResponseEntity<ApiError> unauthorized(UnauthorizedException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of(request.getRequestURI(), "UNAUTHORIZED", exception.getMessage()));
    }

    /** Login by a user an admin has deactivated. */
    @ExceptionHandler(DisabledException.class)
    ResponseEntity<ApiError> accountDeactivated(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiError.of(request.getRequestURI(), "ACCOUNT_DEACTIVATED",
                        "Your account has been deactivated. Please contact the admin."));
    }

    /** Wrong role or not the owner (thrown by CurrentUserService and the organiser services). */
    @ExceptionHandler(ForbiddenException.class)
    ResponseEntity<ApiError> forbidden(ForbiddenException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiError.of(request.getRequestURI(), "FORBIDDEN", exception.getMessage()));
    }

    /** Duplicate name, or a row that is still in use (e.g. an event with bookings). */
    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ApiError> conflict(ConflictException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of(request.getRequestURI(), "CONFLICT", exception.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ApiError> invalidCredentials(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiError.of(request.getRequestURI(), "INVALID_CREDENTIALS", "Invalid email or password"));
    }

    /** @PreAuthorize denials (e.g. attendee calling an admin endpoint) are 403, not 500. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> accessDenied(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiError.of(request.getRequestURI(), "FORBIDDEN", "You do not have permission to do this"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpectedError(Exception exception, HttpServletRequest request) {
        LOG.error("Unhandled error during {}", request.getRequestURI(), exception);
        return ResponseEntity.internalServerError()
                .body(ApiError.of(request.getRequestURI(), "INTERNAL_ERROR", "An unexpected error occurred"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
                                                             HttpHeaders headers, HttpStatusCode status,
                                                             WebRequest request) {
        HttpServletRequest servletRequest = ((ServletWebRequest) request).getRequest();
        ApiError error = mvcError(exception, servletRequest.getRequestURI(), status);
        return super.handleExceptionInternal(exception, error, headers, status, request);
    }

    private ApiError mvcError(Exception exception, String path, HttpStatusCode status) {
        if (exception instanceof MethodArgumentNotValidException validation) {
            String message = validation.getBindingResult().getFieldErrors().stream()
                    .map(field -> field.getField() + ": " + field.getDefaultMessage())
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining(", "));
            return ApiError.of(path, "VALIDATION_ERROR", message.isEmpty() ? "Invalid request" : message);
        }
        if (exception instanceof HttpMessageNotReadableException) {
            return ApiError.of(path, "INVALID_REQUEST", "Request body is missing or contains invalid JSON");
        }
        if (exception instanceof HandlerMethodValidationException validation && !validation.isForReturnValue()) {
            return ApiError.of(path, "VALIDATION_ERROR", "Request parameters are invalid");
        }
        if (status.is5xxServerError()) {
            LOG.error("Unhandled error during {}", path, exception);
        }
        return defaultError(path, status.value());
    }

    static ApiError defaultError(String path, int status) {
        return switch (status) {
            case 400 -> ApiError.of(path, "INVALID_REQUEST", "Invalid request");
            case 401 -> ApiError.of(path, "UNAUTHORIZED", "Authentication is required");
            case 403 -> ApiError.of(path, "FORBIDDEN", "Access is denied");
            case 404 -> ApiError.of(path, "NOT_FOUND", "Resource was not found");
            case 405 -> ApiError.of(path, "METHOD_NOT_ALLOWED", "HTTP method is not allowed");
            case 415 -> ApiError.of(path, "UNSUPPORTED_MEDIA_TYPE", "Unsupported content type");
            default -> status >= 500
                    ? ApiError.of(path, "INTERNAL_ERROR", "An unexpected error occurred")
                    : ApiError.of(path, "REQUEST_ERROR", "Request could not be processed");
        };
    }
}
