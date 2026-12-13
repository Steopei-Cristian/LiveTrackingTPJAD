package com.livetracking.fleet.availability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RideAvailabilityTest {

    @Mock
    private RideRepository rideRepository;

    private RideAvailability availability;

    @BeforeEach
    void setUp() {
        availability = new RideAvailability(rideRepository);
    }

    @Test
    void aTruckOnAnInProgressRideIsBusy() {
        UUID vehicleId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "A"),
                new Place(46.78, 23.64, "B"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                1000.0,
                120.0,
                Instant.now());
        ride.assign(vehicleId, driverId);
        ride.start(Instant.now());
        when(rideRepository.findByStatus(RideStatus.IN_PROGRESS)).thenReturn(List.of(ride));

        assertThat(availability.busyVehicleIds()).containsExactly(vehicleId);
        assertThat(availability.busyDriverIds()).containsExactly(driverId);
    }

    @Test
    void plannedAndCompletedRidesDoNotMakeATruckBusy() {
        when(rideRepository.findByStatus(RideStatus.IN_PROGRESS)).thenReturn(List.of());

        assertThat(availability.busyVehicleIds()).isEmpty();
        assertThat(availability.busyDriverIds()).isEmpty();
    }
}
