package com.livetracking.auth.login;

/**
 * Thrown by {@link AuthService#login} when the e-mail is unknown or the password does not match. The two cases share
 * one message so a caller cannot tell which was wrong. {@link com.livetracking.auth.config.GlobalExceptionHandler}
 * turns it into a 401 response.
 */
public class InvalidCredentialsException extends RuntimeException {

    /**
     * Creates the exception with the fixed message {@code Invalid email or password.}
     */
    public InvalidCredentialsException() {
        super("Invalid email or password.");
    }
}
