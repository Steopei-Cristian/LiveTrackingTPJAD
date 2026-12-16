package com.livetracking.fleet.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.api.fleet.StatsResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.common.BadRequestException;
import com.livetracking.fleet.common.ForbiddenException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.common.UpstreamException;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import com.livetracking.fleet.tracking.TrackingClient;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @Mock
    private RideRepository rideRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private TrackingClient trackingClient;

    private StatsService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC);
        service = new StatsService(rideRepository, driverRepository, vehicleRepository, trackingClient, clock);
    }

    private static Ride completedRide(UUID vehicleId, UUID driverId, double distanceM, String completedAt) {
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Destination"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                distanceM,
                600.0,
                Instant.parse("2026-12-01T08:00:00Z"));
        if (vehicleId != null && driverId != null) {
            ride.assign(vehicleId, driverId);
        }
        Instant done = Instant.parse(completedAt);
        ride.start(done.minusSeconds(600));
        ride.complete(done);
        return ride;
    }

    private void stubCounts(long inProgress, long planned) {
        when(rideRepository.countByStatus(RideStatus.IN_PROGRESS)).thenReturn(inProgress);
        when(rideRepository.countByStatus(RideStatus.PLANNED)).thenReturn(planned);
    }

    private void stubWindow(List<Ride> rides) {
        when(rideRepository.findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        eq(RideStatus.COMPLETED), any(Instant.class), any(Instant.class)))
                .thenReturn(rides);
    }

    @Test
    void countsCompletedRidesInThePeriodAndCurrentInProgressAndPlanned() {
        stubWindow(List.of(
                completedRide(null, null, 1000, "2026-12-15T10:00:00Z"),
                completedRide(null, null, 2000, "2026-12-15T11:00:00Z")));
        stubCounts(1, 2);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16), null);

        assertThat(stats.rides()).isEqualTo(new StatsResponse.RideCounts(2, 1, 2));
    }

    @Test
    void usesDrivenDistanceAndFallsBackToPlannedForRidesWithoutPoints() {
        Ride driven = completedRide(null, null, 8000, "2026-12-15T10:00:00Z");
        Ride noPoints = completedRide(null, null, 5000, "2026-12-15T11:00:00Z");
        stubWindow(List.of(driven, noPoints));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of(driven.getId(), 8119.3));

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null);

        assertThat(stats.distance().totalKm()).isEqualTo(13.1);
        assertThat(stats.distance().averageKmPerRide()).isEqualTo(6.6);
        assertThat(stats.distanceMeasured()).isTrue();
    }

    @Test
    void fallsBackToPlannedDistancesWhenTrackingIsDown() {
        stubWindow(List.of(
                completedRide(null, null, 8000, "2026-12-15T10:00:00Z"),
                completedRide(null, null, 5000, "2026-12-15T11:00:00Z")));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenThrow(new UpstreamException("down"));

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null);

        assertThat(stats.distance().totalKm()).isEqualTo(13.0);
        assertThat(stats.distanceMeasured()).isFalse();
    }

    @Test
    void queryWindowUsesBucharestMidnight() {
        stubWindow(List.of());
        stubCounts(0, 0);

        service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null);

        org.mockito.Mockito.verify(rideRepository)
                .findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        RideStatus.COMPLETED,
                        Instant.parse("2026-12-14T22:00:00Z"),
                        Instant.parse("2026-12-15T22:00:00Z"));
    }

    @Test
    void ridesAreBucketedByBucharestDateAroundMidnight() {
        // 21:30Z is 23:30 on the 15th in Bucharest, 22:10Z is 00:10 on the 16th.
        stubWindow(List.of(
                completedRide(null, null, 1000, "2026-12-15T21:30:00Z"),
                completedRide(null, null, 2000, "2026-12-15T22:10:00Z")));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 16), null);

        assertThat(stats.perDay()).containsExactly(
                new StatsResponse.DayStats(LocalDate.of(2026, 12, 15), 1, 1.0),
                new StatsResponse.DayStats(LocalDate.of(2026, 12, 16), 1, 2.0));
    }

    @Test
    void zeroFillsEveryDayOfThePeriod() {
        stubWindow(List.of(completedRide(null, null, 3000, "2026-12-12T10:00:00Z")));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 16), null);

        assertThat(stats.perDay()).hasSize(7);
        assertThat(stats.perDay().get(0).date()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(stats.perDay().get(6).date()).isEqualTo(LocalDate.of(2026, 12, 16));
        assertThat(stats.perDay().get(2))
                .isEqualTo(new StatsResponse.DayStats(LocalDate.of(2026, 12, 12), 1, 3.0));
        assertThat(stats.perDay().get(0)).isEqualTo(new StatsResponse.DayStats(LocalDate.of(2026, 12, 10), 0, 0.0));
    }

    @Test
    void allTimeStartsAtTheFirstCompletedRide() {
        Ride first = completedRide(null, null, 1000, "2026-12-05T10:00:00Z");
        when(rideRepository.findFirstByStatusOrderByCompletedAtAsc(RideStatus.COMPLETED))
                .thenReturn(Optional.of(first));
        stubWindow(List.of(first));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());

        StatsResponse stats = service.fleetStats(null, null, null);

        assertThat(stats.from()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(stats.to()).isEqualTo(TODAY);
        assertThat(stats.perDay()).hasSize(12);
    }

    @Test
    void allTimeWithNoRidesIsJustToday() {
        when(rideRepository.findFirstByStatusOrderByCompletedAtAsc(RideStatus.COMPLETED))
                .thenReturn(Optional.empty());
        stubWindow(List.of());
        stubCounts(0, 0);

        StatsResponse stats = service.fleetStats(null, null, null);

        assertThat(stats.from()).isEqualTo(TODAY);
        assertThat(stats.to()).isEqualTo(TODAY);
        assertThat(stats.perDay()).containsExactly(new StatsResponse.DayStats(TODAY, 0, 0.0));
        assertThat(stats.rides().completed()).isZero();
        assertThat(stats.distance().averageKmPerRide()).isZero();
    }

    @Test
    void fleetWideFillsPerTruckAndPerDriverSortedByKmAndSkipsDeleted() {
        UUID truckA = UUID.randomUUID();
        UUID truckB = UUID.randomUUID();
        UUID driverA = UUID.randomUUID();
        UUID driverB = UUID.randomUUID();
        stubWindow(List.of(
                completedRide(truckA, driverA, 10_000, "2026-12-15T10:00:00Z"),
                completedRide(truckB, driverB, 30_000, "2026-12-15T11:00:00Z"),
                completedRide(truckB, driverB, 20_000, "2026-12-15T12:00:00Z"),
                completedRide(null, null, 4_000, "2026-12-15T13:00:00Z")));
        stubCounts(0, 0);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());
        when(vehicleRepository.findAllById(any())).thenReturn(List.of(
                new Vehicle(truckA, "CJ-01-AAA", "Volvo", 46.7, 23.6),
                new Vehicle(truckB, "CJ-02-BBB", "MAN", 46.7, 23.6)));
        when(driverRepository.findAllById(any())).thenReturn(List.of(
                new Driver(driverA, UUID.randomUUID(), "Ana Ionescu", "0711", "L1"),
                new Driver(driverB, UUID.randomUUID(), "Andrei Pop", "0722", "L2")));

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), null);

        assertThat(stats.rides().completed()).isEqualTo(4);
        assertThat(stats.distance().totalKm()).isEqualTo(64.0);
        assertThat(stats.perTruck()).containsExactly(
                new StatsResponse.TruckStats(truckB, "CJ-02-BBB", 2, 50.0),
                new StatsResponse.TruckStats(truckA, "CJ-01-AAA", 1, 10.0));
        assertThat(stats.perDriver()).containsExactly(
                new StatsResponse.DriverStats(driverB, "Andrei Pop", 2, 50.0),
                new StatsResponse.DriverStats(driverA, "Ana Ionescu", 1, 10.0));
    }

    @Test
    void oneDriverHasNoPerTruckOrPerDriver() {
        UUID driverId = UUID.randomUUID();
        when(driverRepository.findById(driverId))
                .thenReturn(Optional.of(new Driver(driverId, UUID.randomUUID(), "Andrei Pop", "0722", "L2")));
        when(rideRepository.findByStatusAndDriverIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        eq(RideStatus.COMPLETED), eq(driverId), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(completedRide(UUID.randomUUID(), driverId, 7_000, "2026-12-15T10:00:00Z")));
        when(rideRepository.countByStatusAndDriverId(RideStatus.IN_PROGRESS, driverId)).thenReturn(1L);
        when(rideRepository.countByStatusAndDriverId(RideStatus.PLANNED, driverId)).thenReturn(3L);
        when(trackingClient.drivenDistances(anyList())).thenReturn(Map.of());

        StatsResponse stats = service.fleetStats(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15), driverId);

        assertThat(stats.rides()).isEqualTo(new StatsResponse.RideCounts(1, 1, 3));
        assertThat(stats.distance().totalKm()).isEqualTo(7.0);
        assertThat(stats.perTruck()).isEmpty();
        assertThat(stats.perDriver()).isEmpty();
    }

    @Test
    void unknownDriverIs404() {
        UUID driverId = UUID.randomUUID();
        when(driverRepository.findById(driverId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.fleetStats(LocalDate.of(2026, 12, 15), TODAY, driverId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Driver not found.");
    }

    @Test
    void driverStatsResolvesTheDriverFromTheUserId() {
        UUID userId = UUID.randomUUID();
        UUID driverId = UUID.randomUUID();
        when(driverRepository.findByUserId(userId))
                .thenReturn(Optional.of(new Driver(driverId, userId, "Andrei Pop", "0722", "L2")));
        when(rideRepository.findByStatusAndDriverIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        eq(RideStatus.COMPLETED), eq(driverId), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of());
        when(rideRepository.countByStatusAndDriverId(any(), eq(driverId))).thenReturn(0L);

        StatsResponse stats = service.driverStats(userId, LocalDate.of(2026, 12, 15), TODAY);

        assertThat(stats.rides().completed()).isZero();
        assertThat(stats.perTruck()).isEmpty();
        assertThat(stats.perDriver()).isEmpty();
    }

    @Test
    void accountWithoutDriverIs403() {
        UUID userId = UUID.randomUUID();
        when(driverRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.driverStats(userId, null, null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("This account is not a driver.");
    }

    @Test
    void startAfterEndIs400() {
        lenient().when(rideRepository.countByStatus(any())).thenReturn(0L);

        assertThatThrownBy(() -> service.fleetStats(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 15), null))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("The start date must be on or before the end date.");
    }
}
