package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.api.fleet.SuggestedVehicleResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.internal.NearestVehicleResponse;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.tracking.TrackingClient;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SuggestionServiceTest {

    @Mock
    private RideService rideService;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private Availability availability;

    @Mock
    private TrackingClient trackingClient;

    private SuggestionService suggestionService;

    private final Vehicle alpha = new Vehicle(UUID.randomUUID(), "CJ-01-AAA", "Volvo FH", 46.70, 23.50);
    private final Vehicle bravo = new Vehicle(UUID.randomUUID(), "CJ-02-BBB", "Scania R", 46.71, 23.51);
    private final Vehicle charlie = new Vehicle(UUID.randomUUID(), "CJ-03-CCC", "MAN TGX", 46.72, 23.52);

    private final Ride ride = new Ride(
            UUID.randomUUID(),
            new Place(46.77, 23.62, "Depot"),
            new Place(46.78, 23.64, "Warehouse"),
            List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
            2100.0,
            300.0,
            Instant.parse("2026-12-13T10:00:00Z"));

    @BeforeEach
    void setUp() {
        suggestionService = new SuggestionService(rideService, vehicleRepository, availability, trackingClient);
    }

    @Test
    void ordersFreeTrucksByDistanceFromTheOrigin() {
        when(rideService.require(ride.getId())).thenReturn(ride);
        when(vehicleRepository.findAll()).thenReturn(List.of(alpha, bravo, charlie));
        when(availability.busyVehicleIds()).thenReturn(Set.of());
        when(trackingClient.nearest(eq(46.77), eq(23.62), anyList())).thenReturn(List.of(
                new NearestVehicleResponse(charlie.getId(), 800.0),
                new NearestVehicleResponse(alpha.getId(), 1200.5),
                new NearestVehicleResponse(bravo.getId(), null)));

        List<SuggestedVehicleResponse> result = suggestionService.suggest(ride.getId());

        assertThat(result).containsExactly(
                new SuggestedVehicleResponse(charlie.getId(), "CJ-03-CCC", "MAN TGX", 800.0),
                new SuggestedVehicleResponse(alpha.getId(), "CJ-01-AAA", "Volvo FH", 1200.5),
                new SuggestedVehicleResponse(bravo.getId(), "CJ-02-BBB", "Scania R", null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void leavesOutBusyTrucks() {
        when(rideService.require(ride.getId())).thenReturn(ride);
        when(vehicleRepository.findAll()).thenReturn(List.of(alpha, bravo, charlie));
        when(availability.busyVehicleIds()).thenReturn(Set.of(bravo.getId()));
        when(trackingClient.nearest(anyDouble(), anyDouble(), anyList())).thenReturn(List.of(
                new NearestVehicleResponse(alpha.getId(), 500.0),
                new NearestVehicleResponse(charlie.getId(), 900.0)));

        List<SuggestedVehicleResponse> result = suggestionService.suggest(ride.getId());

        ArgumentCaptor<List<UUID>> ids = ArgumentCaptor.forClass(List.class);
        verify(trackingClient).nearest(eq(46.77), eq(23.62), ids.capture());
        assertThat(ids.getValue()).containsExactlyInAnyOrder(alpha.getId(), charlie.getId());
        assertThat(result).extracting(SuggestedVehicleResponse::vehicleId)
                .containsExactly(alpha.getId(), charlie.getId());
    }

    @Test
    void appendsTrucksTrackingDidNotReturn() {
        when(rideService.require(ride.getId())).thenReturn(ride);
        when(vehicleRepository.findAll()).thenReturn(List.of(alpha, bravo, charlie));
        when(availability.busyVehicleIds()).thenReturn(Set.of());
        when(trackingClient.nearest(anyDouble(), anyDouble(), anyList())).thenReturn(List.of(
                new NearestVehicleResponse(bravo.getId(), 300.0)));

        List<SuggestedVehicleResponse> result = suggestionService.suggest(ride.getId());

        assertThat(result).containsExactly(
                new SuggestedVehicleResponse(bravo.getId(), "CJ-02-BBB", "Scania R", 300.0),
                new SuggestedVehicleResponse(alpha.getId(), "CJ-01-AAA", "Volvo FH", null),
                new SuggestedVehicleResponse(charlie.getId(), "CJ-03-CCC", "MAN TGX", null));
    }

    @Test
    void ignoresTrucksTrackingReturnsThatWereNotAsked() {
        when(rideService.require(ride.getId())).thenReturn(ride);
        when(vehicleRepository.findAll()).thenReturn(List.of(alpha));
        when(availability.busyVehicleIds()).thenReturn(Set.of());
        when(trackingClient.nearest(anyDouble(), anyDouble(), anyList())).thenReturn(List.of(
                new NearestVehicleResponse(UUID.randomUUID(), 10.0),
                new NearestVehicleResponse(alpha.getId(), 20.0)));

        assertThat(suggestionService.suggest(ride.getId()))
                .containsExactly(new SuggestedVehicleResponse(alpha.getId(), "CJ-01-AAA", "Volvo FH", 20.0));
    }

    @Test
    void returnsNothingWithoutCallingTrackingWhenNoTruckIsFree() {
        when(rideService.require(ride.getId())).thenReturn(ride);
        when(vehicleRepository.findAll()).thenReturn(List.of(alpha, bravo));
        when(availability.busyVehicleIds()).thenReturn(Set.of(alpha.getId(), bravo.getId()));

        assertThat(suggestionService.suggest(ride.getId())).isEmpty();
        verifyNoInteractions(trackingClient);
    }

    @Test
    void unknownRideIsNotFound() {
        UUID id = UUID.randomUUID();
        when(rideService.require(id)).thenThrow(new NotFoundException("Ride not found."));

        assertThatThrownBy(() -> suggestionService.suggest(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Ride not found.");
        verifyNoInteractions(trackingClient);
    }
}
