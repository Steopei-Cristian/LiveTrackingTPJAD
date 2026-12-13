package com.livetracking.simulator.state;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimulatorStateTest {

    private static final UUID VEHICLE_ID = UUID.fromString("00000000-0000-0000-0000-000000000101");
    private static final UUID RIDE_ID = UUID.fromString("00000000-0000-0000-0000-000000000201");
    private static final UUID DRIVER_ID = UUID.fromString("00000000-0000-0000-0000-000000000011");
    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");

    @Test
    void loadsBootstrapFleetIdempotentlyAndReportsParkedTruck() {
        SimulatorState state = new SimulatorState();
        InternalVehicleResponse vehicle = new InternalVehicleResponse(VEHICLE_ID, 46.77, 23.62);

        state.loadFleet(List.of(vehicle, vehicle));
        state.loadFleet(List.of(vehicle));

        assertThat(state.vehicleCount()).isEqualTo(1);
        var result = only(state.advance(Duration.ofSeconds(1), 10, NOW));
        assertThat(result.position())
                .satisfies(position -> {
                    assertThat(position.vehicleId()).isEqualTo(VEHICLE_ID);
                    assertThat(position.rideId()).isNull();
                    assertThat(position.driverUserId()).isNull();
                    assertThat(position.lat()).isEqualTo(46.77);
                    assertThat(position.lon()).isEqualTo(23.62);
                    assertThat(position.speedKmh()).isZero();
                });
        assertThat(result.completion()).isNull();
    }

    @Test
    void createDeleteAndUnknownDeleteAreIdempotent() {
        SimulatorState state = new SimulatorState();
        state.addVehicle(VEHICLE_ID, 46.77, 23.62);
        state.addVehicle(VEHICLE_ID, 1, 2);
        state.removeVehicle(UUID.randomUUID());

        assertThat(state.vehicleCount()).isEqualTo(1);
        state.removeVehicle(VEHICLE_ID);
        state.removeVehicle(VEHICLE_ID);
        assertThat(state.vehicleCount()).isZero();
    }

    @Test
    void advancesAlongRouteAtConfiguredSimulatedSpeedAndComputesBearing() {
        SimulatorState state = stateWithTruck();
        List<LatLon> route = List.of(new LatLon(0, 0), new LatLon(0, 0.02));
        RideStartedEvent event = new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID, route, 2_000, 10);
        assertThat(state.startRide(event)).isTrue();

        var midpoint = only(state.advance(Duration.ofSeconds(5), 1, NOW)).position();
        assertThat(midpoint.vehicleId()).isEqualTo(VEHICLE_ID);
        assertThat(midpoint.rideId()).isEqualTo(RIDE_ID);
        assertThat(midpoint.driverUserId()).isEqualTo(DRIVER_ID);
        assertThat(midpoint.lat()).isCloseTo(0, org.assertj.core.data.Offset.offset(0.000001));
        assertThat(midpoint.lon()).isCloseTo(0.01, org.assertj.core.data.Offset.offset(0.000001));
        assertThat(midpoint.heading()).isCloseTo(90, org.assertj.core.data.Offset.offset(0.001));
        assertThat(midpoint.speedKmh()).isEqualTo(720);
        assertThat(event.route()).containsExactly(new LatLon(0, 0), new LatLon(0, 0.02));
    }

    @Test
    void completesOnceThenKeepsTruckParkedAtDestination() {
        SimulatorState state = stateWithTruck();
        state.startRide(new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(46, 23), new LatLon(46.01, 23.01)), 100, 1));

        var arrival = only(state.advance(Duration.ofSeconds(1), 1, NOW));
        assertThat(arrival.position().rideId()).isEqualTo(RIDE_ID);
        assertThat(arrival.position().lat()).isEqualTo(46.01);
        assertThat(arrival.position().lon()).isEqualTo(23.01);
        assertThat(arrival.position().speedKmh()).isZero();
        assertThat(arrival.completion()).isNotNull().extracting(completed -> completed.rideId()).isEqualTo(RIDE_ID);

        var parked = only(state.advance(Duration.ofSeconds(1), 1, NOW.plusSeconds(1)));
        assertThat(parked.position().rideId()).isNull();
        assertThat(parked.position().driverUserId()).isNull();
        assertThat(parked.position().lat()).isEqualTo(46.01);
        assertThat(parked.position().lon()).isEqualTo(23.01);
        assertThat(parked.position().speedKmh()).isZero();
        assertThat(parked.completion()).isNull();
        assertThat(state.startRide(new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(0, 0), new LatLon(0, 1)), 1, 1))).isFalse();
    }

    @Test
    void onePointOrNonPositiveDurationArrivesOnNextTick() {
        SimulatorState onePoint = stateWithTruck();
        onePoint.startRide(new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(1, 2)), 5, 20));
        var onePointArrival = only(onePoint.advance(Duration.ofSeconds(1), 10, NOW));
        assertThat(onePointArrival.position().lat()).isEqualTo(1);
        assertThat(onePointArrival.position().lon()).isEqualTo(2);
        assertThat(onePointArrival.completion()).isNotNull();

        SimulatorState zeroDuration = stateWithTruck();
        zeroDuration.startRide(new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(1, 2), new LatLon(3, 4)), 5, 0));
        var zeroArrival = only(zeroDuration.advance(Duration.ofSeconds(1), 10, NOW));
        assertThat(zeroArrival.position().lat()).isEqualTo(3);
        assertThat(zeroArrival.position().lon()).isEqualTo(4);
        assertThat(zeroArrival.completion()).isNotNull();
    }

    @Test
    void ignoresDuplicateAndConflictingStartsWithoutReplacingCurrentRun() {
        SimulatorState state = stateWithTruck();
        RideStartedEvent event = new RideStartedEvent(RIDE_ID, VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(0, 0), new LatLon(0, 1)), 100, 100);
        assertThat(state.startRide(event)).isTrue();
        assertThat(state.startRide(event)).isTrue();
        assertThat(state.startRide(new RideStartedEvent(UUID.randomUUID(), VEHICLE_ID, DRIVER_ID,
                List.of(new LatLon(1, 1), new LatLon(2, 2)), 200, 200))).isFalse();

        var tick = only(state.advance(Duration.ofSeconds(5), 1, NOW));
        assertThat(tick.position().rideId()).isEqualTo(RIDE_ID);
    }

    private static SimulatorState stateWithTruck() {
        SimulatorState state = new SimulatorState();
        state.addVehicle(VEHICLE_ID, 46.77, 23.62);
        return state;
    }

    private static SimulatorState.TickResult only(List<SimulatorState.TickResult> results) {
        assertThat(results).hasSize(1);
        return results.getFirst();
    }
}
