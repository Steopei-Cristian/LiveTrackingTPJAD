package com.livetracking.fleet.config;

import com.livetracking.contracts.common.ErrorResponse;
import com.livetracking.fleet.common.BadRequestException;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.ForbiddenException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.common.UpstreamException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns exceptions raised by controllers and services into a uniform JSON {@link ErrorResponse} with the right
 * HTTP status.
 *
 * <p>Mapping: {@code BadRequestException} and request-parsing or validation errors to 400,
 * {@code ForbiddenException} to 403, {@code NotFoundException} to 404, {@code ConflictException} to 409,
 * {@code UpstreamException} to 502. Authentication (401) and authorisation (403 by role) failures are produced
 * earlier by {@code SecurityConfig}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Creates the handler; Spring instantiates it. */
    public GlobalExceptionHandler() {}

    /**
     * Maps {@link BadRequestException} to HTTP 400.
     *
     * @param ex the exception; its message becomes the error message
     * @return a 400 response with the error body
     */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage()));
    }

    /**
     * Maps {@link ForbiddenException} to HTTP 403.
     *
     * @param ex the exception; its message becomes the error message
     * @return a 403 response with the error body
     */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(HttpStatus.FORBIDDEN.value(), ex.getMessage()));
    }

    /**
     * Maps {@link NotFoundException} to HTTP 404.
     *
     * @param ex the exception; its message becomes the error message
     * @return a 404 response with the error body
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage()));
    }

    /**
     * Maps {@link ConflictException} to HTTP 409.
     *
     * @param ex the exception; its message becomes the error message
     * @return a 409 response with the error body
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage()));
    }

    /**
     * Maps {@link UpstreamException} to HTTP 502.
     *
     * @param ex the exception; its message becomes the error message
     * @return a 502 response with the error body
     */
    @ExceptionHandler(UpstreamException.class)
    public ResponseEntity<ErrorResponse> handleUpstream(UpstreamException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ErrorResponse(HttpStatus.BAD_GATEWAY.value(), ex.getMessage()));
    }

    /**
     * Maps a failed bean validation of a request body to HTTP 400, reporting only the first violated field.
     *
     * @param ex the validation failure holding the field errors
     * @return a 400 response whose message is {@code field: reason}, or a generic text when no field error exists
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() != null
                        ? error.getField() + ": " + error.getDefaultMessage()
                        : "Invalid value for " + error.getField() + ".")
                .orElse("Invalid request.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }

    /**
     * Maps an unparseable request body (malformed JSON, wrong types) to HTTP 400.
     *
     * @param ex the parse failure; its details are not exposed to the client
     * @return a 400 response with the message "Invalid request body."
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Invalid request body."));
    }

    /**
     * Maps a path or query parameter of the wrong type (a bad UUID, date or enum value) to HTTP 400.
     *
     * @param ex the mismatch; its parameter name is echoed in the message
     * @return a 400 response with the message "Invalid value for {name}."
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Invalid value for " + ex.getName() + "."));
    }
}
