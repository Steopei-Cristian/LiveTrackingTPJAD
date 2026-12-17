package com.livetracking.fleet.common;

/**
 * Signals that the request conflicts with the current state of a resource: a duplicate, a busy truck or driver, or a ride that is no longer planned. Also used when no route exists between two points.
 *
 * <p>Unchecked; {@code GlobalExceptionHandler} turns it into an HTTP 409 (Conflict) response whose body carries the
 * message.
 */
public class ConflictException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     */
    public ConflictException(String message) {
        super(message);
    }
}
