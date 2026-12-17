package com.livetracking.fleet.common;

/**
 * Signals a request that is well-formed but semantically invalid, such as a reversed date range.
 *
 * <p>Unchecked; {@code GlobalExceptionHandler} turns it into an HTTP 400 (Bad Request) response whose body carries the
 * message.
 */
public class BadRequestException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     */
    public BadRequestException(String message) {
        super(message);
    }
}
