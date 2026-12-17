package com.livetracking.fleet.common;

/**
 * Signals that the caller is authenticated but not allowed to do this, for example a user with no driver profile or a driver touching another driver's ride.
 *
 * <p>Unchecked; {@code GlobalExceptionHandler} turns it into an HTTP 403 (Forbidden) response whose body carries the
 * message.
 */
public class ForbiddenException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     */
    public ForbiddenException(String message) {
        super(message);
    }
}
