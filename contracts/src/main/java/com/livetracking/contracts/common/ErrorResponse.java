package com.livetracking.contracts.common;

/**
 * The one error body every service returns, so the frontend handles failures in a single way.
 *
 * @param status  the HTTP status code of the response, repeated in the body
 * @param message a human-readable explanation, safe to show to the user
 */
public record ErrorResponse(int status, String message) {}
