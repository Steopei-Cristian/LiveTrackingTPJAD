package com.livetracking.tracking.api;

/**
 * Signals that the requested ride has no tracking record; translated to HTTP 404 by
 * {@link TrackingExceptionHandler}.
 */
public class TrackingNotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message explanation returned to the client in the error body; not {@code null}
     */
    public TrackingNotFoundException(String message) { super(message); }
}
