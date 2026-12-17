package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Queues;
import com.livetracking.contracts.event.RideCompletedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes {@code ride.completed} messages (published by the gps-simulator on {@code trucks.events}) from the
 * queue {@code fleet.ride.completed} and marks the ride completed.
 */
@Component
public class RideCompletedListener {

    /** Service that performs the completion. */
    private final DriverRideService driverRideService;

    /**
     * Creates the listener.
     *
     * @param driverRideService service that completes rides; must not be null
     */
    public RideCompletedListener(DriverRideService driverRideService) {
        this.driverRideService = driverRideService;
    }

    /**
     * Handles one completion message.
     *
     * @param event the completion message; a null event or one without a ride id is silently ignored
     */
    @RabbitListener(queues = Queues.FLEET_RIDE_COMPLETED)
    public void onRideCompleted(RideCompletedEvent event) {
        if (event != null && event.rideId() != null) {
            driverRideService.complete(event.rideId());
        }
    }
}
