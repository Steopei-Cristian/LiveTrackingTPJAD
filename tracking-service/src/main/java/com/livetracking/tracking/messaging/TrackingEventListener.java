package com.livetracking.tracking.messaging;

import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import com.livetracking.contracts.event.RideCompletedEvent;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import com.livetracking.contracts.event.Queues;
import com.livetracking.tracking.position.TrackingDataService;
import java.time.Clock;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Consumes the RabbitMQ queues of tracking-service ({@code tracking.gps.position}, ride started and completed,
 * vehicle deleted, simulator started, notification created, as named in {@link Queues}) and hands each event to
 * {@link TrackingDataService}. Notification events are relayed straight to the dispatcher-only STOMP topic
 * {@code /topic/notifications}. An exception thrown by a listener method makes Spring AMQP reject the message.
 */
@Component
public class TrackingEventListener {
    /** Domain service that persists the events. */
    private final TrackingDataService service;
    /** Source of the start and completion instants, which the events do not carry. */
    private final Clock clock;
    /** Sends notifications to the STOMP broker. */
    private final SimpMessagingTemplate messaging;

    /**
     * Creates the listener.
     *
     * @param service   domain service; not {@code null}
     * @param clock     clock used to stamp ride start and completion; not {@code null}
     * @param messaging STOMP messaging template; not {@code null}
     */
    public TrackingEventListener(TrackingDataService service, Clock clock, SimpMessagingTemplate messaging) {
        this.service = service;
        this.clock = clock;
        this.messaging = messaging;
    }

    /**
     * Handles a GPS fix from the simulator.
     *
     * @param event the fix; not {@code null}
     * @throws org.springframework.dao.DataAccessException if persisting the fix fails
     */
    @RabbitListener(queues = Queues.TRACKING_GPS_POSITION)
    public void onPosition(GpsPositionEvent event) {
        service.recordPosition(event);
    }

    /**
     * Handles the start of a ride, stamping it with the current time.
     *
     * @param event the ride-started event; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the insert fails
     */
    @RabbitListener(queues = Queues.TRACKING_RIDE_STARTED)
    public void onRideStarted(RideStartedEvent event) {
        service.startRide(event.rideId(), event.vehicleId(), event.driverUserId(), clock.instant());
    }

    /**
     * Handles the completion of a ride, stamping it with the current time.
     *
     * @param event the ride-completed event; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the update fails
     */
    @RabbitListener(queues = Queues.TRACKING_RIDE_COMPLETED)
    public void onRideCompleted(RideCompletedEvent event) {
        service.completeRide(event.rideId(), clock.instant());
    }

    /**
     * Handles the deletion of a vehicle by removing its last known position.
     *
     * @param event the vehicle-deleted event; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the delete fails
     */
    @RabbitListener(queues = Queues.TRACKING_VEHICLE_DELETED)
    public void onVehicleDeleted(VehicleDeletedEvent event) {
        service.deleteVehicle(event.vehicleId());
    }

    /**
     * Handles a simulator restart by discarding rides that were still in progress.
     *
     * @param event the simulator-started event; its content is not used
     * @throws org.springframework.dao.DataAccessException if the cleanup fails
     */
    @RabbitListener(queues = Queues.TRACKING_SIMULATOR_STARTED)
    public void onSimulatorStarted(SimulatorStartedEvent event) {
        service.simulatorStarted();
    }

    /**
     * Relays a notification to dispatchers subscribed to {@code /topic/notifications}.
     *
     * @param event the notification event; ignored when {@code null} or when it carries no notification
     */
    @RabbitListener(queues = Queues.TRACKING_NOTIFICATION_CREATED)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        if (event == null || event.notification() == null) {
            return;
        }
        messaging.convertAndSend(Topics.NOTIFICATIONS, event.notification());
    }
}
