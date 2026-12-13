package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Duration;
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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = {"seed.enabled=false", "spring.rabbitmq.listener.simple.auto-startup=true"})
@Testcontainers
@Import(TestJwtConfig.class)
class SimulatorStartedListenerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management"));

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    private Vehicle v1;
    private Vehicle v2;
    private Driver d1;
    private Driver d2;

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        driverRepository.deleteAll();
        vehicleRepository.deleteAll();

        v1 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-01-TRK", "Volvo", 46.77, 23.62));
        v2 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "Scania", 46.78, 23.64));
        d1 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Andrei", "111", "L1"));
        d2 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Maria", "222", "L2"));
    }

    private Ride saveInProgressRide(Vehicle v, Driver d) {
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Dest"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                Instant.parse("2026-12-13T10:00:00Z"));
        ride.assign(v.getId(), d.getId());
        ride.start(Instant.parse("2026-12-13T10:05:00Z"));
        return rideRepository.save(ride);
    }

    private void announceSimulatorStarted() {
        rabbitTemplate.convertAndSend(
                Events.EXCHANGE, Events.SIMULATOR_STARTED, new SimulatorStartedEvent(Instant.now()));
    }

    @Test
    void resetsRidesWhenTheSimulatorStarts() {
        Ride first = saveInProgressRide(v1, d1);
        Ride second = saveInProgressRide(v2, d2);

        announceSimulatorStarted();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            for (Ride ride : List.of(first, second)) {
                Ride updated = rideRepository.findById(ride.getId()).orElseThrow();
                assertThat(updated.getStatus()).isEqualTo(RideStatus.PLANNED);
                assertThat(updated.getStartedAt()).isNull();
            }
        });
    }

    @Test
    void aSecondAnnouncementChangesNothing() {
        Ride ride = saveInProgressRide(v1, d1);

        announceSimulatorStarted();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(
                        rideRepository.findById(ride.getId()).orElseThrow().getStatus())
                .isEqualTo(RideStatus.PLANNED));
        long versionAfterReset = rideRepository.findById(ride.getId()).orElseThrow().getVersion();

        // The sentinel shows when the second announcement has been handled: it is the only ride
        // in progress, so once it is planned the ride reset earlier has been looked at again.
        Ride sentinel = saveInProgressRide(v2, d2);
        announceSimulatorStarted();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(
                        rideRepository.findById(sentinel.getId()).orElseThrow().getStatus())
                .isEqualTo(RideStatus.PLANNED));
        Ride reloaded = rideRepository.findById(ride.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(RideStatus.PLANNED);
        assertThat(reloaded.getStartedAt()).isNull();
        assertThat(reloaded.getVersion()).isEqualTo(versionAfterReset);
    }
}
