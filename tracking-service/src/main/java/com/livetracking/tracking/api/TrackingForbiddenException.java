package com.livetracking.tracking.api;

/**
 * Signals that the caller is authenticated but may not see the requested ride; translated to HTTP 403 by
 * {@link TrackingExceptionHandler}.
 */
public class TrackingForbiddenException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message explanation returned to the client in the error body; not {@code null}
     */
    public TrackingForbiddenException(String message) { super(message); }
}
