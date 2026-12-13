package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.api.fleet.RideRequest;
import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.UpstreamException;
import com.livetracking.fleet.driver.DriverService;
import com.livetracking.fleet.route.Route;
import com.livetracking.fleet.route.RouteClient;
import com.livetracking.fleet.vehicle.VehicleService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RideServiceTest {

    @Mock
    private RideRepository rideRepository;

    @Mock
    private RouteClient routeClient;

    @Mock
    private VehicleService vehicleService;

    @Mock
    private DriverService driverService;

    private Clock clock;
    private RideService rideService;

    private static final Place ORIGIN = new Place(46.77, 23.62, "Depot");
    private static final Place DEST = new Place(46.78, 23.64, "Warehouse");
    private static final Route SAMPLE_ROUTE = new Route(
            List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)), 2100.5, 300.2);

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneOffset.UTC);
        rideService = new RideService(rideRepository, routeClient, vehicleService, driverService, clock);
    }

    @Test
    void createsAPlannedRideWithTheRoute() {
        when(routeClient.route(ORIGIN, DEST)).thenReturn(SAMPLE_ROUTE);
        when(rideRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RideResponse response = rideService.create(new RideRequest(ORIGIN, DEST));

        assertThat(response.id()).isNotNull();
        assertThat(response.status()).isEqualTo(RideStatus.PLANNED);
        assertThat(response.origin()).isEqualTo(ORIGIN);
        assertThat(response.destination()).isEqualTo(DEST);
        assertThat(response.route()).isEqualTo(SAMPLE_ROUTE.points());
        assertThat(response.distanceM()).isEqualTo(2100.5);
        assertThat(response.durationS()).isEqualTo(300.2);
        assertThat(response.vehicleId()).isNull();
        assertThat(response.driverId()).isNull();
        assertThat(response.createdAt()).isEqualTo(clock.instant());
        verify(rideRepository).save(any(Ride.class));
    }

    @Test
    void savesNothingWhenTheRouteLookupFails() {
        when(routeClient.route(ORIGIN, DEST))
                .thenThrow(new UpstreamException("The route service could not be reached."));

        assertThatThrownBy(() -> rideService.create(new RideRequest(ORIGIN, DEST)))
                .isInstanceOf(UpstreamException.class);
        verify(rideRepository, never()).save(any());
    }

    @Test
    void listsNewestFirstAndFiltersByStatus() {
        Ride older = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, Instant.parse("2026-12-13T09:00:00Z"));
        Ride newer = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, Instant.parse("2026-12-13T10:00:00Z"));
        when(rideRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(newer, older));
        when(rideRepository.findByStatusOrderByCreatedAtDesc(RideStatus.PLANNED)).thenReturn(List.of(newer));

        assertThat(rideService.list(null)).extracting(RideResponse::id).containsExactly(newer.getId(), older.getId());
        assertThat(rideService.list(RideStatus.PLANNED)).extracting(RideResponse::id).containsExactly(newer.getId());
    }

    @Test
    void updatingTheDestinationRefetchesTheRoute() {
        Ride ride = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, clock.instant());
        Place newDest = new Place(46.80, 23.70, "Airport");
        Route newRoute = new Route(List.of(new LatLon(46.77, 23.62), new LatLon(46.80, 23.70)), 8500.0, 900.0);
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));
        when(routeClient.route(ORIGIN, newDest)).thenReturn(newRoute);
        when(rideRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RideResponse updated = rideService.update(ride.getId(), new RideRequest(ORIGIN, newDest));

        verify(routeClient).route(ORIGIN, newDest);
        assertThat(updated.destination()).isEqualTo(newDest);
        assertThat(updated.distanceM()).isEqualTo(8500.0);
        assertThat(updated.durationS()).isEqualTo(900.0);
        assertThat(updated.route()).isEqualTo(newRoute.points());
    }

    @Test
    void updatingOnlyALabelKeepsTheRoute() {
        Ride ride = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, clock.instant());
        Place relabeledDest = new Place(DEST.lat(), DEST.lon(), "North Gate");
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));
        when(rideRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RideResponse updated = rideService.update(ride.getId(), new RideRequest(ORIGIN, relabeledDest));

        verify(routeClient, never()).route(any(), any());
        assertThat(updated.destination().label()).isEqualTo("North Gate");
        assertThat(updated.route()).isEqualTo(SAMPLE_ROUTE.points());
    }

    @Test
    void refusesToChangeARideInProgress() {
        Ride ride = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, clock.instant());
        ride.start(clock.instant());
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.update(ride.getId(), new RideRequest(ORIGIN, DEST)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Only a planned ride can be changed.");
    }

    @Test
    void refusesToDeleteACompletedRide() {
        Ride ride = new Ride(
                UUID.randomUUID(), ORIGIN, DEST, SAMPLE_ROUTE.points(), 2100.0, 300.0, clock.instant());
        ride.start(clock.instant());
        ride.complete(clock.instant().plusSeconds(60));
        when(rideRepository.findById(ride.getId())).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.delete(ride.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Only a planned ride can be changed.");
        verify(rideRepository, never()).delete(any());
    }
}
