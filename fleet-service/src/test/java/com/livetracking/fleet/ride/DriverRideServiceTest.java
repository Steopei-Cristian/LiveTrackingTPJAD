package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.argThat;

import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.ForbiddenException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.notification.NotificationRepository;
import com.livetracking.fleet.notification.NotificationService;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@Testcontainers
@Import({TestJwtConfig.class, DriverRideServiceTest.FixedClockConfig.class})
class DriverRideServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-13T12:00:00Z");

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private DriverRideService service;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @MockitoSpyBean
    private NotificationService notificationService;

    private Vehicle vehicle1;
    private Vehicle vehicle2;
    private Driver driver1;
    private Driver driver2;

    private static final List<LatLon> ROUTE = List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64));

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        driverRepository.deleteAll();
        vehicleRepository.deleteAll();
        notificationRepository.deleteAll();
        reset(rabbitTemplate);

        vehicle1 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-01-TRK", "Volvo", 46.77, 23.62));
        vehicle2 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "Scania", 46.78, 23.63));
        driver1 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Andrei", "111", "L1"));
        driver2 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Maria", "222", "L2"));
    }

    private Ride saveRide(Instant createdAt, Vehicle v, Driver d) {
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Dest"),
                ROUTE,
                2100.0,
                300.0,
                createdAt);
        if (v != null && d != null) {
            ride.assign(v.getId(), d.getId());
        }
        return rideRepository.save(ride);
    }

    @Test
    void startsTheRideAndAnnouncesIt() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        RideResponse started = service.start(ride.getId(), driver1.getUserId());

        assertThat(started.status()).isEqualTo(RideStatus.IN_PROGRESS);
        assertThat(started.startedAt()).isEqualTo(FIXED_NOW);
        verify(rabbitTemplate)
                .convertAndSend(
                        Events.EXCHANGE,
                        Events.RIDE_STARTED,
                        new RideStartedEvent(
                                ride.getId(),
                                vehicle1.getId(),
                                driver1.getUserId(),
                                ROUTE,
                                2100.0,
                                300.0));
    }

    @Test
    void refusesARideWithoutATruck() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), null, null);

        assertThatThrownBy(() -> service.start(ride.getId(), driver1.getUserId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The ride needs a truck and a driver before it can start.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void refusesAnotherDriversRide() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        assertThatThrownBy(() -> service.start(ride.getId(), driver2.getUserId()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("This ride is assigned to another driver.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void refusesAnAccountWithoutADriverRow() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        assertThatThrownBy(() -> service.start(ride.getId(), UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("This account is not a driver.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void refusesWhenTheTruckIsOnAnotherRide() {
        Ride active = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle1, driver2);
        active.start(Instant.parse("2026-12-13T09:30:00Z"));
        rideRepository.save(active);

        Ride planned = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        assertThatThrownBy(() -> service.start(planned.getId(), driver1.getUserId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The truck is already on a ride.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void refusesWhenTheDriverIsOnAnotherRide() {
        Ride active = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle2, driver1);
        active.start(Instant.parse("2026-12-13T09:30:00Z"));
        rideRepository.save(active);

        Ride planned = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        assertThatThrownBy(() -> service.start(planned.getId(), driver1.getUserId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The driver is already on a ride.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void refusesARideThatAlreadyStarted() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);
        ride.start(Instant.parse("2026-12-13T11:00:00Z"));
        rideRepository.save(ride);

        assertThatThrownBy(() -> service.start(ride.getId(), driver1.getUserId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("The ride has already started.");
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void twoSimultaneousStartsPublishOnce() throws Exception {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Object> f1 = pool.submit(() -> runStart(ride.getId(), driver1.getUserId(), ready, go));
            Future<Object> f2 = pool.submit(() -> runStart(ride.getId(), driver1.getUserId(), ready, go));
            ready.await();
            go.countDown();

            Object r1 = f1.get();
            Object r2 = f2.get();
            List<Object> results = List.of(r1, r2);
            assertThat(results.stream().filter(RideResponse.class::isInstance).count()).isEqualTo(1);
            assertThat(results.stream().filter(ConflictException.class::isInstance).count()).isEqualTo(1);
        }

        verify(rabbitTemplate, times(1)).convertAndSend(eq(Events.EXCHANGE), eq(Events.RIDE_STARTED), any(RideStartedEvent.class));
    }

    private Object runStart(UUID rideId, UUID userId, CountDownLatch ready, CountDownLatch go) {
        ready.countDown();
        try {
            go.await();
            return service.start(rideId, userId);
        } catch (ConflictException ex) {
            return ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return ex;
        }
    }

    @Test
    void startCreatesARideStartedNotification() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        service.start(ride.getId(), driver1.getUserId());

        verify(notificationService).rideStarted(argThat(started -> started.getId().equals(ride.getId())));
        assertThat(notificationRepository.findAll())
                .singleElement()
                .satisfies(n -> {
                    assertThat(n.getType()).isEqualTo(NotificationType.RIDE_STARTED);
                    assertThat(n.getRideId()).isEqualTo(ride.getId());
                    assertThat(n.getVehicleId()).isEqualTo(vehicle1.getId());
                    assertThat(n.getBody()).isEqualTo("Andrei · CJ-01-TRK · Origin → Dest");
                });
        verify(rabbitTemplate)
                .convertAndSend(eq(Events.EXCHANGE), eq(Events.NOTIFICATION_CREATED), any(NotificationCreatedEvent.class));
    }

    @Test
    void startRejectedBecauseTruckIsBusyCreatesNoNotification() {
        Ride active = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle1, driver2);
        active.start(Instant.parse("2026-12-13T09:30:00Z"));
        rideRepository.save(active);
        Ride planned = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        assertThatThrownBy(() -> service.start(planned.getId(), driver1.getUserId()))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(notificationService);
        assertThat(notificationRepository.count()).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void completeCreatesARideCompletedNotification() {
        Ride ride = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);
        ride.start(Instant.parse("2026-12-13T10:05:00Z"));
        rideRepository.save(ride);

        service.complete(ride.getId());

        verify(notificationService).rideCompleted(argThat(completed -> completed.getId().equals(ride.getId())));
        assertThat(notificationRepository.findAll())
                .singleElement()
                .satisfies(n -> {
                    assertThat(n.getType()).isEqualTo(NotificationType.RIDE_COMPLETED);
                    assertThat(n.getTitle()).isEqualTo("Ride completed");
                });
    }

    @Test
    void completeOfARideNotInProgressCreatesNoNotification() {
        Ride planned = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle1, driver1);

        service.complete(planned.getId());
        service.complete(UUID.randomUUID());

        verifyNoInteractions(notificationService);
        assertThat(notificationRepository.count()).isZero();
    }

    @Test
    void currentPrefersTheRideInProgress() {
        Ride planned = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle1, driver1);
        Ride active = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle2, driver1);
        active.start(Instant.parse("2026-12-13T10:05:00Z"));
        rideRepository.save(active);

        RideResponse current = service.current(driver1.getUserId());

        assertThat(current.id()).isEqualTo(active.getId());
        assertThat(current.id()).isNotEqualTo(planned.getId());
    }

    @Test
    void currentFallsBackToTheEarliestPlannedRide() {
        Ride earlier = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle1, driver1);
        saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle2, driver1);

        RideResponse current = service.current(driver1.getUserId());

        assertThat(current.id()).isEqualTo(earlier.getId());
    }

    @Test
    void currentIs404WhenNothingIsAssigned() {
        assertThatThrownBy(() -> service.current(driver1.getUserId()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("No ride assigned.");
    }

    @Test
    void historyListsOnlyOwnCompletedRidesNewestFirst() {
        Ride older = saveRide(Instant.parse("2026-12-13T08:00:00Z"), vehicle1, driver1);
        older.start(Instant.parse("2026-12-13T08:10:00Z"));
        older.complete(Instant.parse("2026-12-13T08:30:00Z"));
        rideRepository.save(older);

        Ride newer = saveRide(Instant.parse("2026-12-13T09:00:00Z"), vehicle1, driver1);
        newer.start(Instant.parse("2026-12-13T09:10:00Z"));
        newer.complete(Instant.parse("2026-12-13T09:40:00Z"));
        rideRepository.save(newer);

        Ride otherDriver = saveRide(Instant.parse("2026-12-13T10:00:00Z"), vehicle2, driver2);
        otherDriver.start(Instant.parse("2026-12-13T10:10:00Z"));
        otherDriver.complete(Instant.parse("2026-12-13T10:30:00Z"));
        rideRepository.save(otherDriver);

        saveRide(Instant.parse("2026-12-13T11:00:00Z"), vehicle1, driver1);

        List<RideResponse> history = service.history(driver1.getUserId());

        assertThat(history).extracting(RideResponse::id).containsExactly(newer.getId(), older.getId());
    }
}
