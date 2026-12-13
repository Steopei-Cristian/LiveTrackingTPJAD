package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.reset;

import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@Testcontainers
@Import(TestJwtConfig.class)
class RideResetServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private RideResetService service;

    @Autowired
    private DriverRideService driverRideService;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private Vehicle vehicle1;
    private Vehicle vehicle2;
    private Driver driver1;
    private Driver driver2;

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        driverRepository.deleteAll();
        vehicleRepository.deleteAll();
        reset(rabbitTemplate);

        vehicle1 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-01-TRK", "Volvo", 46.77, 23.62));
        vehicle2 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "Scania", 46.78, 23.63));
        driver1 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Andrei", "111", "L1"));
        driver2 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Maria", "222", "L2"));
    }

    private Ride newRide(Vehicle v, Driver d) {
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Dest"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                Instant.parse("2026-12-13T10:00:00Z"));
        if (v != null && d != null) {
            ride.assign(v.getId(), d.getId());
        }
        return ride;
    }

    private Ride saveInProgressRide(Vehicle v, Driver d) {
        Ride ride = newRide(v, d);
        ride.start(Instant.parse("2026-12-13T10:05:00Z"));
        return rideRepository.save(ride);
    }

    private Ride saveCompletedRide(Vehicle v, Driver d) {
        Ride ride = newRide(v, d);
        ride.start(Instant.parse("2026-12-13T08:05:00Z"));
        ride.complete(Instant.parse("2026-12-13T08:30:00Z"));
        return rideRepository.save(ride);
    }

    @Test
    void resetsEveryRideInProgressToPlanned() {
        Ride first = saveInProgressRide(vehicle1, driver1);
        Ride second = saveInProgressRide(vehicle2, driver2);

        int reset = service.resetInProgressRides();

        assertThat(reset).isEqualTo(2);
        for (Ride ride : List.of(first, second)) {
            Ride reloaded = rideRepository.findById(ride.getId()).orElseThrow();
            assertThat(reloaded.getStatus()).isEqualTo(RideStatus.PLANNED);
            assertThat(reloaded.getStartedAt()).isNull();
            assertThat(reloaded.getVehicleId()).isEqualTo(ride.getVehicleId());
            assertThat(reloaded.getDriverId()).isEqualTo(ride.getDriverId());
        }
    }

    @Test
    void leavesPlannedAndCompletedRidesAlone() {
        Ride planned = rideRepository.save(newRide(vehicle1, driver1));
        Ride completed = saveCompletedRide(vehicle2, driver2);
        Ride active = saveInProgressRide(vehicle2, driver2);

        int reset = service.resetInProgressRides();

        assertThat(reset).isEqualTo(1);
        assertThat(rideRepository.findById(active.getId()).orElseThrow().getStatus()).isEqualTo(RideStatus.PLANNED);

        Ride reloadedPlanned = rideRepository.findById(planned.getId()).orElseThrow();
        assertThat(reloadedPlanned.getStatus()).isEqualTo(RideStatus.PLANNED);
        assertThat(reloadedPlanned.getVersion()).isEqualTo(planned.getVersion());

        Ride reloadedCompleted = rideRepository.findById(completed.getId()).orElseThrow();
        assertThat(reloadedCompleted.getStatus()).isEqualTo(RideStatus.COMPLETED);
        assertThat(reloadedCompleted.getStartedAt()).isEqualTo(completed.getStartedAt());
        assertThat(reloadedCompleted.getCompletedAt()).isEqualTo(completed.getCompletedAt());
        assertThat(reloadedCompleted.getVersion()).isEqualTo(completed.getVersion());
    }

    @Test
    void doesNothingWhenNoRideIsInProgress() {
        Ride planned = rideRepository.save(newRide(vehicle1, driver1));

        assertThat(service.resetInProgressRides()).isZero();
        assertThat(service.resetInProgressRides()).isZero();

        Ride reloaded = rideRepository.findById(planned.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(RideStatus.PLANNED);
        assertThat(reloaded.getVersion()).isEqualTo(planned.getVersion());
    }

    @Test
    void aResetRideCanBeStartedAgain() {
        Ride ride = rideRepository.save(newRide(vehicle1, driver1));
        driverRideService.start(ride.getId(), driver1.getUserId());

        service.resetInProgressRides();
        RideResponse restarted = driverRideService.start(ride.getId(), driver1.getUserId());

        assertThat(restarted.status()).isEqualTo(RideStatus.IN_PROGRESS);
        assertThat(restarted.startedAt()).isNotNull();
    }
}
