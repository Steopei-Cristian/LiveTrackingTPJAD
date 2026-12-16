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

@Service
public class NotificationService {

    static final String RIDE_STARTED_TITLE = "Ride started";
    static final String RIDE_COMPLETED_TITLE = "Ride completed";

    private final NotificationRepository notificationRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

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

    @Transactional(propagation = Propagation.MANDATORY)
    public NotificationResponse rideStarted(Ride ride) {
        return create(NotificationType.RIDE_STARTED, RIDE_STARTED_TITLE, ride);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public NotificationResponse rideCompleted(Ride ride) {
        return create(NotificationType.RIDE_COMPLETED, RIDE_COMPLETED_TITLE, ride);
    }

    @Transactional(readOnly = true)
    public NotificationListResponse list() {
        List<NotificationResponse> notifications = notificationRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(NotificationService::toResponse)
                .toList();
        return new NotificationListResponse(notificationRepository.countByReadAtIsNull(), notifications);
    }

    @Transactional
    public NotificationResponse markRead(UUID id) {
        Notification notification = notificationRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Notification not found."));
        notification.markRead(clock.instant());
        notificationRepository.save(notification);
        return toResponse(notification);
    }

    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(clock.instant());
    }

    private NotificationResponse create(NotificationType type, String title, Ride ride) {
        Notification notification = new Notification(
                UUID.randomUUID(), type, ride.getId(), ride.getVehicleId(), title, body(ride), clock.instant());
        notificationRepository.save(notification);
        NotificationResponse response = toResponse(notification);
        eventPublisher.publishEvent(new NotificationStored(response));
        return response;
    }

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

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getType(), n.getRideId(), n.getVehicleId(), n.getTitle(), n.getBody(), n.getCreatedAt(),
                n.isRead());
    }
}
