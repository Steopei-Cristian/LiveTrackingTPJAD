package com.livetracking.tracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of tracking-service (port 8083).
 *
 * <p>The service owns {@code tracking_db} (PostgreSQL with PostGIS): the latest position of every vehicle and the
 * recorded points of every ride. It consumes GPS, ride, vehicle and notification events from RabbitMQ and pushes
 * live positions and notifications to browsers over STOMP on {@code /ws}.
 */
@SpringBootApplication
public class TrackingServiceApplication {

    /**
     * Creates the application object; Spring Boot instantiates it, nothing is held here.
     */
    public TrackingServiceApplication() {
    }

    /**
     * Starts the Spring Boot application.
     *
     * @param args command-line arguments forwarded to Spring Boot; may be empty
     */
    public static void main(String[] args) {
        SpringApplication.run(TrackingServiceApplication.class, args);
    }
}
