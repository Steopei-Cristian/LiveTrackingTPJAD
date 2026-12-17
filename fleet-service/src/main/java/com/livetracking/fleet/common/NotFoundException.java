package com.livetracking.fleet.common;

/**
 * Signals that the requested vehicle, driver, ride or notification does not exist.
 *
 * <p>Unchecked; {@code GlobalExceptionHandler} turns it into an HTTP 404 (Not Found) response whose body carries the
 * message.
 */
public class NotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     */
    public NotFoundException(String message) {
        super(message);
    }
}
