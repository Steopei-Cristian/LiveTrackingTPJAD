package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.RideCompletedEvent;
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
class RideCompletedListenerIT {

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

    private Ride savePlannedRide() {
        return rideRepository.save(new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Dest"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                Instant.parse("2026-12-13T10:00:00Z")));
    }

    @Test
    void completesARideInProgress() {
        Ride ride = saveInProgressRide(v1, d1);

        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(ride.getId()));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            Ride updated = rideRepository.findById(ride.getId()).orElseThrow();
            assertThat(updated.getStatus()).isEqualTo(RideStatus.COMPLETED);
            assertThat(updated.getCompletedAt()).isNotNull();
        });
    }

    @Test
    void ignoresASecondDelivery() {
        Ride ride = saveInProgressRide(v1, d1);
        Ride sentinel = saveInProgressRide(v2, d2);

        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(ride.getId()));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            Ride updated = rideRepository.findById(ride.getId()).orElseThrow();
            assertThat(updated.getStatus()).isEqualTo(RideStatus.COMPLETED);
        });
        Instant firstCompletedAt = rideRepository.findById(ride.getId()).orElseThrow().getCompletedAt();

        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(ride.getId()));
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(sentinel.getId()));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(rideRepository.findById(sentinel.getId()).orElseThrow().getStatus())
                    .isEqualTo(RideStatus.COMPLETED);
        });
        assertThat(rideRepository.findById(ride.getId()).orElseThrow().getCompletedAt()).isEqualTo(firstCompletedAt);
    }

    @Test
    void ignoresAnUnknownRide() {
        Ride real = saveInProgressRide(v1, d1);

        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(UUID.randomUUID()));
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(real.getId()));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(rideRepository.findById(real.getId()).orElseThrow().getStatus())
                    .isEqualTo(RideStatus.COMPLETED);
        });
    }

    @Test
    void ignoresAPlannedRide() {
        Ride planned = savePlannedRide();
        Ride sentinel = saveInProgressRide(v1, d1);

        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(planned.getId()));
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, new RideCompletedEvent(sentinel.getId()));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(rideRepository.findById(sentinel.getId()).orElseThrow().getStatus())
                    .isEqualTo(RideStatus.COMPLETED);
        });
        Ride reloaded = rideRepository.findById(planned.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(RideStatus.PLANNED);
        assertThat(reloaded.getCompletedAt()).isNull();
    }
}
