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

@Component
public class TrackingEventListener {
    private final TrackingDataService service;
    private final Clock clock;
    private final SimpMessagingTemplate messaging;

    public TrackingEventListener(TrackingDataService service, Clock clock, SimpMessagingTemplate messaging) {
        this.service = service;
        this.clock = clock;
        this.messaging = messaging;
    }

    @RabbitListener(queues = Queues.TRACKING_GPS_POSITION)
    public void onPosition(GpsPositionEvent event) {
        service.recordPosition(event);
    }

    @RabbitListener(queues = Queues.TRACKING_RIDE_STARTED)
    public void onRideStarted(RideStartedEvent event) {
        service.startRide(event.rideId(), event.vehicleId(), event.driverUserId(), clock.instant());
    }

    @RabbitListener(queues = Queues.TRACKING_RIDE_COMPLETED)
    public void onRideCompleted(RideCompletedEvent event) {
        service.completeRide(event.rideId(), clock.instant());
    }

    @RabbitListener(queues = Queues.TRACKING_VEHICLE_DELETED)
    public void onVehicleDeleted(VehicleDeletedEvent event) {
        service.deleteVehicle(event.vehicleId());
    }

    @RabbitListener(queues = Queues.TRACKING_SIMULATOR_STARTED)
    public void onSimulatorStarted(SimulatorStartedEvent event) {
        service.simulatorStarted();
    }

    @RabbitListener(queues = Queues.TRACKING_NOTIFICATION_CREATED)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        if (event == null || event.notification() == null) {
            return;
        }
        messaging.convertAndSend(Topics.NOTIFICATIONS, event.notification());
    }
}
