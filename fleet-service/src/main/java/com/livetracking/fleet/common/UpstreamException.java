package com.livetracking.fleet.common;

/**
 * Signals that another system (auth-service, tracking-service or Mapbox) failed, was unreachable, or is not
 * configured.
 *
 * <p>Unchecked; {@code GlobalExceptionHandler} turns it into an HTTP 502 (Bad Gateway) response whose body carries
 * the message.
 */
public class UpstreamException extends RuntimeException {

    /**
     * Creates the exception without an underlying cause.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     */
    public UpstreamException(String message) {
        super(message);
    }

    /**
     * Creates the exception with the low-level failure that triggered it.
     *
     * @param message text returned to the client in the error body; should be safe to show to users
     * @param cause the underlying client or I/O exception, kept for logging and not shown to the client
     */
    public UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
