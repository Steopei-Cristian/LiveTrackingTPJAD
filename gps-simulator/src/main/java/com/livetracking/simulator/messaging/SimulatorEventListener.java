package com.livetracking.simulator.messaging;

import com.livetracking.contracts.event.Queues;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.simulator.state.SimulatorState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes the simulator's RabbitMQ queues and applies each event to {@link SimulatorState}: new vehicles join the
 * fleet, deleted ones leave it, and a started ride gives its vehicle a route to drive. Invalid or duplicate events
 * are logged or ignored instead of failing, so one bad message never blocks the queue.
 */
@Component
public class SimulatorEventListener {

    /** Logger for ignored events. */
    private static final Logger log = LoggerFactory.getLogger(SimulatorEventListener.class);

    /** In-memory state that the events modify. */
    private final SimulatorState state;

    /**
     * Creates the listener.
     *
     * @param state simulator state; not {@code null}
     */
    public SimulatorEventListener(SimulatorState state) {
        this.state = state;
    }

    /**
     * Adds a new vehicle, parked at its depot.
     *
     * @param event the vehicle-created event; ignored with a warning when {@code null} or without a vehicle id
     */
    @RabbitListener(queues = Queues.SIMULATOR_VEHICLE_CREATED)
    public void vehicleCreated(VehicleCreatedEvent event) {
        if (event == null || event.vehicleId() == null) {
            log.warn("Ignoring invalid vehicle.created event");
            return;
        }
        state.addVehicle(event.vehicleId(), event.depotLat(), event.depotLon());
    }

    /**
     * Removes a vehicle from the fleet, which also drops any ride it was driving.
     *
     * @param event the vehicle-deleted event; ignored when {@code null}
     */
    @RabbitListener(queues = Queues.SIMULATOR_VEHICLE_DELETED)
    public void vehicleDeleted(VehicleDeletedEvent event) {
        if (event != null) {
            state.removeVehicle(event.vehicleId());
        }
    }

    /**
     * Starts driving a ride's route; the event is logged and dropped if the state refuses it.
     *
     * @param event the ride-started event with the route to follow; {@code null} is refused
     */
    @RabbitListener(queues = Queues.SIMULATOR_RIDE_STARTED)
    public void rideStarted(RideStartedEvent event) {
        if (!state.startRide(event)) {
            log.warn("Ignored unknown, invalid, duplicate, or conflicting ride.started event: {}",
                    event == null ? null : event.rideId());
        }
    }
}
