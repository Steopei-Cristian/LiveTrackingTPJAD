package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Queues;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes {@code simulator.started} messages (published by the gps-simulator on {@code trucks.events}) from the
 * queue {@code fleet.simulator.started} and resets rides that were being driven by the previous simulator run.
 */
@Component
public class SimulatorStartedListener {

    /** Service that performs the reset. */
    private final RideResetService rideResetService;

    /**
     * Creates the listener.
     *
     * @param rideResetService service that resets rides in progress; must not be null
     */
    public SimulatorStartedListener(RideResetService rideResetService) {
        this.rideResetService = rideResetService;
    }

    /**
     * Handles one simulator start message.
     *
     * @param event the start message; its content is not used, the message itself is the signal
     */
    @RabbitListener(queues = Queues.FLEET_SIMULATOR_STARTED)
    public void onSimulatorStarted(SimulatorStartedEvent event) {
        rideResetService.resetInProgressRides();
    }
}
