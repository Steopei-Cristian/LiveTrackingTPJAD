package com.livetracking.simulator.state;

import com.livetracking.simulator.config.SimulatorProperties;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The simulator's heartbeat: once per tick ({@code simulator.tick}, default 1 s) it advances every vehicle in
 * {@link SimulatorState} and publishes the resulting GPS positions, and a ride-completed event for each vehicle
 * that has just arrived. Scheduling is enabled by {@code @EnableScheduling} on the application class.
 */
@Component
public class GpsPositionScheduler {

    /** State that is advanced on every tick. */
    private final SimulatorState state;
    /** Publishes the produced events to RabbitMQ. */
    private final SimulatorEventPublisher publisher;
    /** Supplies the tick length and the speed factor. */
    private final SimulatorProperties properties;
    /** Source of the {@code recordedAt} timestamp shared by all positions of one tick. */
    private final Clock clock;

    /**
     * Creates the scheduler.
     *
     * @param state          simulator state; not {@code null}
     * @param publisher      event publisher; not {@code null}
     * @param properties     validated simulator settings; not {@code null}
     * @param simulatorClock clock used to timestamp the positions; not {@code null}
     */
    public GpsPositionScheduler(
            SimulatorState state,
            SimulatorEventPublisher publisher,
            SimulatorProperties properties,
            Clock simulatorClock) {
        this.state = state;
        this.publisher = publisher;
        this.properties = properties;
        this.clock = simulatorClock;
    }

    /**
     * Runs one simulation step and publishes its events; invoked by the scheduler at a fixed rate.
     *
     * @throws org.springframework.amqp.AmqpException if publishing to RabbitMQ fails; the remaining events of this
     *                                                tick are dropped and the next tick runs normally
     */
    @Scheduled(fixedRateString = "${simulator.tick:1s}")
    public void publishTick() {
        for (SimulatorState.TickResult result :
                state.advance(properties.tick(), properties.speedFactor(), clock.instant())) {
            publisher.position(result.position());
            if (result.completion() != null) {
                publisher.rideCompleted(result.completion());
            }
        }
    }
}
