package com.livetracking.auth.user;

/**
 * Thrown when an account is created with an e-mail that already exists.
 * {@link com.livetracking.auth.config.GlobalExceptionHandler} turns it into a 409 response.
 */
public class EmailTakenException extends RuntimeException {

    /**
     * Creates the exception with the fixed message {@code A user with this email already exists.}
     */
    public EmailTakenException() {
        super("A user with this email already exists.");
    }
}
