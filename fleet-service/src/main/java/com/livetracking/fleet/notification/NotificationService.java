package com.livetracking.fleet.notification;

import com.livetracking.contracts.api.fleet.NotificationListResponse;
import com.livetracking.contracts.api.fleet.NotificationResponse;
import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and manages dispatcher notifications in {@code fleet_db}.
 *
 * <p>Notifications are created inside the transaction of the ride change that causes them
 * ({@code DriverRideService} starting or completing a ride); a {@link NotificationStored} event then lets
 * {@link NotificationEvents} publish {@code notification.created} to {@code trucks.events} after commit, so
 * tracking-service can push it to dispatchers. The read and list operations back {@link NotificationController},
 * which only the {@code DISPATCHER} role may call.
 */
@Service
public class NotificationService {

    /** Title of a notification about a ride that has started. */
    static final String RIDE_STARTED_TITLE = "Ride started";

    /** Title of a notification about a ride that has completed. */
    static final String RIDE_COMPLETED_TITLE = "Ride completed";

    /** Persistence of notifications. */
    private final NotificationRepository notificationRepository;

    /** Used to put the driver's name in the notification body. */
    private final DriverRepository driverRepository;

    /** Used to put the truck's plate in the notification body. */
    private final VehicleRepository vehicleRepository;

    /** Publishes the in-process event that {@link NotificationEvents} forwards after commit. */
    private final ApplicationEventPublisher eventPublisher;

    /** Time source for creation and read timestamps. */
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param notificationRepository notification persistence; must not be null
     * @param driverRepository driver lookup for the body text; must not be null
     * @param vehicleRepository vehicle lookup for the body text; must not be null
     * @param eventPublisher Spring event publisher; must not be null
     * @param clock time source; must not be null
     */
    public NotificationService(
            NotificationRepository notificationRepository,
            DriverRepository driverRepository,
            VehicleRepository vehicleRepository,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.notificationRepository = notificationRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    /**
     * Records that a ride has started.
     *
     * @param ride the ride that started; its driver and vehicle, if set, are named in the body
     * @return the stored notification
     * @throws org.springframework.transaction.IllegalTransactionStateException when called outside a transaction
     *     (the propagation is {@code MANDATORY}, so the notification always commits or rolls back with the ride)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public NotificationResponse rideStarted(Ride ride) {
        return create(NotificationType.RIDE_STARTED, RIDE_STARTED_TITLE, ride);
    }

    /**
     * Records that a ride has completed.
     *
     * @param ride the ride that completed; its driver and vehicle, if set, are named in the body
     * @return the stored notification
     * @throws org.springframework.transaction.IllegalTransactionStateException when called outside a transaction
     *     (the propagation is {@code MANDATORY}, so the notification always commits or rolls back with the ride)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public NotificationResponse rideCompleted(Ride ride) {
        return create(NotificationType.RIDE_COMPLETED, RIDE_COMPLETED_TITLE, ride);
    }

    /**
     * Lists the newest notifications with the global unread count.
     *
     * @return up to 50 notifications, newest first, and the number of unread notifications over all of them
     */
    @Transactional(readOnly = true)
    public NotificationListResponse list() {
        List<NotificationResponse> notifications = notificationRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(NotificationService::toResponse)
                .toList();
        return new NotificationListResponse(notificationRepository.countByReadAtIsNull(), notifications);
    }

    /**
     * Marks one notification read.
     *
     * @param id id of the notification
     * @return the notification; one that was already read keeps its original read time
     * @throws NotFoundException when no notification has that id (HTTP 404)
     */
    @Transactional
    public NotificationResponse markRead(UUID id) {
        Notification notification = notificationRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        notification.markRead(clock.instant());
        notificationRepository.save(notification);
        return toResponse(notification);
    }

    /** Marks every unread notification read, in one update statement. */
    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(clock.instant());
    }

    /**
     * Stores a notification and raises the in-process event that triggers its publication after commit.
     *
     * @param type kind of event
     * @param title headline text
     * @param ride the ride concerned
     * @return the stored notification
     */
    private NotificationResponse create(NotificationType type, String title, Ride ride) {
        Notification notification = new Notification(
                UUID.randomUUID(), type, ride.getId(), ride.getVehicleId(), title, body(ride), clock.instant());
        notificationRepository.save(notification);
        NotificationResponse response = toResponse(notification);
        // Delivered to RabbitMQ by NotificationEvents only after the surrounding transaction commits.
        eventPublisher.publishEvent(new NotificationStored(response));
        return response;
    }

    /**
     * Builds the detail line: driver name, truck plate and "origin → destination", joined by " · ". Driver and
     * truck are omitted when unassigned or no longer in the database.
     *
     * @param ride the ride concerned
     * @return the body text
     */
    private String body(Ride ride) {
        List<String> parts = new ArrayList<>();
        if (ride.getDriverId() != null) {
            driverRepository.findById(ride.getDriverId()).ifPresent(driver -> parts.add(driver.getName()));
        }
        if (ride.getVehicleId() != null) {
            vehicleRepository.findById(ride.getVehicleId()).ifPresent(vehicle -> parts.add(vehicle.getPlate()));
        }
        parts.add(ride.getOriginLabel() + " → " + ride.getDestinationLabel());
        return String.join(" · ", parts);
    }

    /**
     * Maps a notification to its API representation.
     *
     * @param n the entity to convert
     * @return the response record
     */
    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getType(), n.getRideId(), n.getVehicleId(), n.getTitle(), n.getBody(), n.getCreatedAt(),
                n.isRead());
    }
}
