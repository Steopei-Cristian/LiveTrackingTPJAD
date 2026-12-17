package com.livetracking.tracking.api;

import com.livetracking.contracts.common.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps the exceptions raised by tracking-service controllers to the shared JSON {@link ErrorResponse} body, so
 * clients see the same error shape as for every other service.
 */
@RestControllerAdvice
public class TrackingExceptionHandler {

    /**
     * Creates the advice; Spring instantiates it once at startup.
     */
    public TrackingExceptionHandler() {
    }

    /**
     * Maps a missing ride to HTTP 404.
     *
     * @param exception the exception thrown by the controller; not {@code null}
     * @return a 404 response carrying the exception message
     */
    @ExceptionHandler(TrackingNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(TrackingNotFoundException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /**
     * Maps an access violation to HTTP 403.
     *
     * @param exception the exception thrown by the controller; not {@code null}
     * @return a 403 response carrying the exception message
     */
    @ExceptionHandler(TrackingForbiddenException.class)
    ResponseEntity<ErrorResponse> forbidden(TrackingForbiddenException exception) {
        return response(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    /**
     * Maps every kind of invalid request (bad JSON, failed bean validation, bad path variable, out-of-range
     * coordinates thrown as {@link IllegalArgumentException}) to HTTP 400.
     *
     * @param exception the validation or parsing failure; not {@code null}
     * @return a 400 response whose message is the first field error if there is one, else the exception message,
     *         else a generic text
     */
    @ExceptionHandler({IllegalArgumentException.class, ConstraintViolationException.class,
            MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErrorResponse> badRequest(Exception exception) {
        String message = exception.getMessage();
        // The default message of MethodArgumentNotValidException lists every error; clients only need the first one.
        if (exception instanceof MethodArgumentNotValidException invalid && invalid.getBindingResult().getFieldError() != null) {
            message = invalid.getBindingResult().getFieldError().getDefaultMessage();
        }
        return response(HttpStatus.BAD_REQUEST, message == null || message.isBlank() ? "Request validation failed." : message);
    }

    /**
     * Builds an error response with the shared body.
     *
     * @param status  HTTP status to send; not {@code null}
     * @param message human-readable explanation placed in the body; not {@code null}
     * @return the response entity with status and {@link ErrorResponse} body
     */
    private ResponseEntity<ErrorResponse> response(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), message));
    }
}
