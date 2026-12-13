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

@Component
public class SimulatorEventListener {

    private static final Logger log = LoggerFactory.getLogger(SimulatorEventListener.class);

    private final SimulatorState state;

    public SimulatorEventListener(SimulatorState state) {
        this.state = state;
    }

    @RabbitListener(queues = Queues.SIMULATOR_VEHICLE_CREATED)
    public void vehicleCreated(VehicleCreatedEvent event) {
        if (event == null || event.vehicleId() == null) {
            log.warn("Ignoring invalid vehicle.created event");
            return;
        }
        state.addVehicle(event.vehicleId(), event.depotLat(), event.depotLon());
    }

    @RabbitListener(queues = Queues.SIMULATOR_VEHICLE_DELETED)
    public void vehicleDeleted(VehicleDeletedEvent event) {
        if (event != null) {
            state.removeVehicle(event.vehicleId());
        }
    }

    @RabbitListener(queues = Queues.SIMULATOR_RIDE_STARTED)
    public void rideStarted(RideStartedEvent event) {
        if (!state.startRide(event)) {
            log.warn("Ignored unknown, invalid, duplicate, or conflicting ride.started event: {}",
                    event == null ? null : event.rideId());
        }
    }
}
