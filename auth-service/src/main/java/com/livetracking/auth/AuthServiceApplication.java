package com.livetracking.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of auth-service (port 8081): owns the user accounts, checks passwords, issues the RS256 JWTs and lets
 * fleet-service create and delete driver logins. Needs PostgreSQL (database {@code auth_db}) and the key pair
 * (JWT_PRIVATE_KEY, JWT_PUBLIC_KEY); it does not use RabbitMQ.
 */
@SpringBootApplication
public class AuthServiceApplication {

    /** Creates the application class; Spring Boot instantiates it, it holds no state. */
    public AuthServiceApplication() {}

    /**
     * Starts auth-service.
     *
     * @param args command-line arguments, passed unchanged to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
