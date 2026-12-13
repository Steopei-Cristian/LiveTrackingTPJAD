package com.livetracking.contracts.common;

/** The one error body every service returns. */
public record ErrorResponse(int status, String message) {}
