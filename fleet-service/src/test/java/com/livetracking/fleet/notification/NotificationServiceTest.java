package com.livetracking.fleet.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.livetracking.contracts.api.fleet.NotificationListResponse;
import com.livetracking.contracts.api.fleet.NotificationResponse;
import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class NotificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T14:05:01Z");

    private NotificationRepository repository;
    private DriverRepository driverRepository;
    private VehicleRepository vehicleRepository;
    private ApplicationEventPublisher publisher;
    private NotificationService service;

    private Driver driver;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        driverRepository = mock(DriverRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        publisher = mock(ApplicationEventPublisher.class);
        service = new NotificationService(
                repository, driverRepository, vehicleRepository, publisher, Clock.fixed(NOW, ZoneOffset.UTC));

        driver = new Driver(UUID.randomUUID(), UUID.randomUUID(), "Andrei Pop", "111", "L1");
        vehicle = new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "Scania", 46.77, 23.62);
        when(driverRepository.findById(driver.getId())).thenReturn(Optional.of(driver));
        when(vehicleRepository.findById(vehicle.getId())).thenReturn(Optional.of(vehicle));
        when(repository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Ride ride(boolean withDriver, boolean withTruck) {
        Ride ride = new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Str. Fabricii"),
                new Place(46.78, 23.64, "Piața Mărăști"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                Instant.parse("2026-12-16T10:00:00Z"));
        if (withDriver && withTruck) {
            ride.assign(vehicle.getId(), driver.getId());
        }
        return ride;
    }

    @Test
    void rideStartedBuildsTitleAndBodyAndPublishes() {
        Ride ride = ride(true, true);

        NotificationResponse response = service.rideStarted(ride);

        assertThat(response.type()).isEqualTo(NotificationType.RIDE_STARTED);
        assertThat(response.rideId()).isEqualTo(ride.getId());
        assertThat(response.vehicleId()).isEqualTo(vehicle.getId());
        assertThat(response.title()).isEqualTo("Ride started");
        assertThat(response.body()).isEqualTo("Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști");
        assertThat(response.createdAt()).isEqualTo(NOW);
        assertThat(response.read()).isFalse();
        verify(publisher).publishEvent(new NotificationStored(response));
    }

    @Test
    void rideCompletedUsesItsOwnTitleAndType() {
        NotificationResponse response = service.rideCompleted(ride(true, true));

        assertThat(response.type()).isEqualTo(NotificationType.RIDE_COMPLETED);
        assertThat(response.title()).isEqualTo("Ride completed");
        verify(publisher).publishEvent(new NotificationStored(response));
    }

    @Test
    void bodyLeavesOutAMissingTruck() {
        Ride ride = ride(true, true);
        when(vehicleRepository.findById(vehicle.getId())).thenReturn(Optional.empty());

        NotificationResponse response = service.rideStarted(ride);

        assertThat(response.body()).isEqualTo("Andrei Pop · Str. Fabricii → Piața Mărăști");
    }

    @Test
    void bodyLeavesOutAMissingDriver() {
        Ride ride = ride(true, true);
        when(driverRepository.findById(driver.getId())).thenReturn(Optional.empty());

        NotificationResponse response = service.rideStarted(ride);

        assertThat(response.body()).isEqualTo("CJ-02-TRK · Str. Fabricii → Piața Mărăști");
    }

    @Test
    void listReturnsNewestFirstWithUnreadCount() {
        Notification newer = notification("Ride completed", NOW, null);
        Notification older = notification("Ride started", NOW.minusSeconds(60), NOW);
        when(repository.findTop50ByOrderByCreatedAtDesc()).thenReturn(List.of(newer, older));
        when(repository.countByReadAtIsNull()).thenReturn(7L);

        NotificationListResponse list = service.list();

        assertThat(list.unreadCount()).isEqualTo(7);
        assertThat(list.notifications()).extracting(NotificationResponse::title)
                .containsExactly("Ride completed", "Ride started");
        assertThat(list.notifications()).extracting(NotificationResponse::read).containsExactly(false, true);
    }

    @Test
    void markReadUnknownIs404() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Notification not found.");
    }

    @Test
    void markReadSetsReadAt() {
        Notification unread = notification("Ride started", NOW.minusSeconds(60), null);
        when(repository.findById(unread.getId())).thenReturn(Optional.of(unread));

        NotificationResponse response = service.markRead(unread.getId());

        assertThat(response.read()).isTrue();
        assertThat(unread.getReadAt()).isEqualTo(NOW);
    }

    @Test
    void markReadKeepsAnEarlierReadAt() {
        Instant earlier = NOW.minusSeconds(3600);
        Notification read = notification("Ride started", NOW.minusSeconds(7200), earlier);
        when(repository.findById(read.getId())).thenReturn(Optional.of(read));

        NotificationResponse response = service.markRead(read.getId());

        assertThat(response.read()).isTrue();
        assertThat(read.getReadAt()).isEqualTo(earlier);
    }

    @Test
    void markAllReadStampsEveryUnreadNotification() {
        service.markAllRead();

        ArgumentCaptor<Instant> now = ArgumentCaptor.forClass(Instant.class);
        verify(repository).markAllRead(now.capture());
        assertThat(now.getValue()).isEqualTo(NOW);
    }

    private Notification notification(String title, Instant createdAt, Instant readAt) {
        Notification notification = new Notification(
                UUID.randomUUID(),
                NotificationType.RIDE_STARTED,
                UUID.randomUUID(),
                UUID.randomUUID(),
                title,
                "body",
                createdAt);
        if (readAt != null) {
            notification.markRead(readAt);
        }
        return notification;
    }
}
