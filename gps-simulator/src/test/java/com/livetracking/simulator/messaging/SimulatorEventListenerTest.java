package com.livetracking.simulator.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.simulator.state.SimulatorState;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimulatorEventListenerTest {

    @Test
    void appliesVehicleAndRideEventsIdempotently() {
        UUID vehicleId = UUID.randomUUID();
        UUID rideId = UUID.randomUUID();
        SimulatorState state = new SimulatorState();
        SimulatorEventListener listener = new SimulatorEventListener(state);

        VehicleCreatedEvent created = new VehicleCreatedEvent(vehicleId, 46.77, 23.62);
        listener.vehicleCreated(created);
        listener.vehicleCreated(created);
        assertThat(state.vehicleCount()).isEqualTo(1);

        RideStartedEvent started = new RideStartedEvent(rideId, vehicleId, UUID.randomUUID(),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.63)), 100, 30);
        listener.rideStarted(started);
        listener.rideStarted(started);
        assertThat(state.isOnRide(vehicleId)).isTrue();

        listener.vehicleDeleted(new VehicleDeletedEvent(UUID.randomUUID()));
        assertThat(state.vehicleCount()).isEqualTo(1);
        listener.vehicleDeleted(new VehicleDeletedEvent(vehicleId));
        listener.vehicleDeleted(new VehicleDeletedEvent(vehicleId));
        assertThat(state.vehicleCount()).isZero();
    }
}
