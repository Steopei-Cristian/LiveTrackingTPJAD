package com.livetracking.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the API gateway, the only service the browser talks to (port 8080). It routes /api/auth, /api/tracking and
 * /ws, and the fleet endpoints, to auth-service, tracking-service and fleet-service (routes in application.yml), and
 * rejects every other request that lacks a valid JWT. Needs no database or RabbitMQ; it needs the public key of
 * auth-service (JWT_PUBLIC_KEY) to verify tokens.
 */
@SpringBootApplication
public class GatewayApplication {

    /** Creates the application class; Spring Boot instantiates it, it holds no state. */
    public GatewayApplication() {}

    /**
     * Starts the gateway.
     *
     * @param args command-line arguments, passed unchanged to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
