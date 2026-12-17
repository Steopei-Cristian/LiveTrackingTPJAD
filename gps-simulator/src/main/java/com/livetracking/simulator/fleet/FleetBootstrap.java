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

/**
 * Startup step that loads the fleet: it asks fleet-service for the vehicles (retrying until it answers, because
 * the two services start together), registers them in {@link SimulatorState}, then publishes
 * {@code simulator.started} so that tracking-service and fleet-service reset the rides left in progress by a
 * previous run (the restarted simulator no longer drives them).
 */
@Component
public class FleetBootstrap implements ApplicationRunner {

    /** Logger for bootstrap progress and retry warnings. */
    private static final Logger log = LoggerFactory.getLogger(FleetBootstrap.class);

    /** Client used to read the vehicles. */
    private final FleetClient fleetClient;
    /** In-memory simulator state that receives the vehicles. */
    private final SimulatorState state;
    /** Publishes the {@code simulator.started} event. */
    private final SimulatorEventPublisher publisher;
    /** Supplies the retry delays. */
    private final SimulatorProperties properties;
    /** Source of the timestamp of the started event. */
    private final Clock clock;

    /**
     * Creates the bootstrap step.
     *
     * @param fleetClient    client for fleet-service; not {@code null}
     * @param state          simulator state to fill; not {@code null}
     * @param publisher      event publisher; not {@code null}
     * @param properties     validated simulator settings; not {@code null}
     * @param simulatorClock clock used to timestamp the started event; not {@code null}
     */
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

    /**
     * Loads the fleet and announces that the simulator has started; blocks startup until fleet-service answers.
     *
     * @param args application arguments; not used
     * @throws IllegalStateException if the thread is interrupted while waiting for fleet-service to become
     *                               available
     */
    @Override
    public void run(ApplicationArguments args) {
        List<com.livetracking.contracts.internal.InternalVehicleResponse> vehicles = fetchUntilAvailable();
        state.loadFleet(vehicles);
        publisher.simulatorStarted(new SimulatorStartedEvent(clock.instant()));
        log.info("Loaded {} vehicles from fleet-service and announced simulator start", vehicles.size());
    }

    /**
     * Calls fleet-service until it succeeds, waiting longer after each failure.
     *
     * @return the vehicles returned by fleet-service; may be empty
     * @throws IllegalStateException if the thread is interrupted while waiting between attempts
     */
    private List<com.livetracking.contracts.internal.InternalVehicleResponse> fetchUntilAvailable() {
        Duration maxDelay = positive(properties.bootstrapRetryMaxDelay(), Duration.ofSeconds(5));
        Duration delay = min(positive(properties.bootstrapRetryInitialDelay(), Duration.ofMillis(250)), maxDelay);
        // Exponential backoff: the wait starts at the initial delay, doubles after every failed attempt and is
        // capped at the max delay. There is no attempt limit: the simulator is useless without a fleet, so it keeps
        // trying (and holds startup) until fleet-service is up.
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

    /**
     * Replaces a missing or non-positive duration by a default.
     *
     * @param duration the configured value; may be {@code null}, zero or negative
     * @param fallback value used when {@code duration} is unusable; not {@code null}
     * @return {@code duration} if it is strictly positive, otherwise {@code fallback}
     */
    private static Duration positive(Duration duration, Duration fallback) {
        return duration == null || duration.isNegative() || duration.isZero() ? fallback : duration;
    }

    /**
     * Returns the shorter of two durations.
     *
     * @param left  first duration; not {@code null}
     * @param right second duration; not {@code null}
     * @return {@code left} if it is not longer than {@code right}, otherwise {@code right}
     */
    private static Duration min(Duration left, Duration right) {
        return left.compareTo(right) <= 0 ? left : right;
    }
}
