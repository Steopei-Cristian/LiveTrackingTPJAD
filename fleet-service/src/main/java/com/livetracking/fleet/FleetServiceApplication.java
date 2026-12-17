package com.livetracking.fleet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of fleet-service, the owner of vehicles, drivers, rides, notifications and fleet statistics.
 *
 * <p>Persists to the PostgreSQL database {@code fleet_db}, publishes and consumes events on the RabbitMQ topic
 * exchange {@code trucks.events}, and calls auth-service, tracking-service and Mapbox over HTTP.
 */
@SpringBootApplication
public class FleetServiceApplication {

    /** Creates the application class; Spring Boot never instantiates it, it only carries the annotations. */
    public FleetServiceApplication() {}

    /**
     * Starts the Spring Boot application.
     *
     * @param args command-line arguments forwarded to Spring Boot (property overrides, profiles); may be empty
     */
    public static void main(String[] args) {
        SpringApplication.run(FleetServiceApplication.class, args);
    }
}
