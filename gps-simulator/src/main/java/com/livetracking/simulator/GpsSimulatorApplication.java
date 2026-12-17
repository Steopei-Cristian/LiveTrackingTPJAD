package com.livetracking.simulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of gps-simulator (port 8084), which stands in for real truck telemetry. At startup it loads the
 * vehicles from fleet-service, then once per tick (default 1 s) publishes one GPS position per vehicle to RabbitMQ.
 * Vehicles move only along the route of a ride announced by a {@code ride.started} event, at a speed scaled by
 * {@code simulator.speed-factor} (default 10). The service has no database; all state is in memory.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class GpsSimulatorApplication {

    /**
     * Creates the application object; Spring Boot instantiates it, nothing is held here.
     */
    public GpsSimulatorApplication() {
    }

    /**
     * Starts the Spring Boot application.
     *
     * @param args command-line arguments forwarded to Spring Boot; may be empty
     */
    public static void main(String[] args) {
        SpringApplication.run(GpsSimulatorApplication.class, args);
    }
}
