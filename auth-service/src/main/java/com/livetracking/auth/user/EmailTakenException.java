package com.livetracking.auth.user;

public class EmailTakenException extends RuntimeException {

    public EmailTakenException() {
        super("A user with this email already exists.");
    }
}
