package com.livetracking.simulator.fleet;

import com.livetracking.contracts.event.SimulatorStartedEvent;
import com.livetracking.simulator.config.SimulatorProperties;
import com.livetracking.simulator.state.SimulatorEventPublisher;
import com.livetracking.simulator.state.SimulatorState;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
public class FleetBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FleetBootstrap.class);

    private final FleetClient fleetClient;
    private final SimulatorState state;
    private final SimulatorEventPublisher publisher;
    private final SimulatorProperties properties;
    private final Clock clock;

    public FleetBootstrap(
            FleetClient fleetClient,
            SimulatorState state,
            SimulatorEventPublisher publisher,
            SimulatorProperties properties,
            Clock simulatorClock) {
        this.fleetClient = fleetClient;
        this.state = state;
        this.publisher = publisher;
        this.properties = properties;
        this.clock = simulatorClock;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<com.livetracking.contracts.internal.InternalVehicleResponse> vehicles = fetchUntilAvailable();
        state.loadFleet(vehicles);
        publisher.simulatorStarted(new SimulatorStartedEvent(clock.instant()));
        log.info("Loaded {} vehicles from fleet-service and announced simulator start", vehicles.size());
    }

    private List<com.livetracking.contracts.internal.InternalVehicleResponse> fetchUntilAvailable() {
        Duration maxDelay = positive(properties.bootstrapRetryMaxDelay(), Duration.ofSeconds(5));
        Duration delay = min(positive(properties.bootstrapRetryInitialDelay(), Duration.ofMillis(250)), maxDelay);
        while (true) {
            try {
                return fleetClient.getVehicles();
            } catch (RestClientException | IllegalStateException exception) {
                log.warn("Fleet service is not ready; retrying vehicle bootstrap in {} ms: {}",
                        delay.toMillis(), exception.getMessage());
                try {
                    Thread.sleep(delay.toMillis());
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for fleet-service.", interrupted);
                }
                delay = Duration.ofMillis(Math.min(maxDelay.toMillis(), Math.max(1, delay.toMillis() * 2)));
            }
        }
    }

    private static Duration positive(Duration duration, Duration fallback) {
        return duration == null || duration.isNegative() || duration.isZero() ? fallback : duration;
    }

    private static Duration min(Duration left, Duration right) {
        return left.compareTo(right) <= 0 ? left : right;
    }
}
