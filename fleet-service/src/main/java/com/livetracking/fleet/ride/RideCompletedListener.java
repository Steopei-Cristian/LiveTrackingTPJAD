package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Queues;
import com.livetracking.contracts.event.RideCompletedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RideCompletedListener {

    private final DriverRideService driverRideService;

    public RideCompletedListener(DriverRideService driverRideService) {
        this.driverRideService = driverRideService;
    }

    @RabbitListener(queues = Queues.FLEET_RIDE_COMPLETED)
    public void onRideCompleted(RideCompletedEvent event) {
        if (event != null && event.rideId() != null) {
            driverRideService.complete(event.rideId());
        }
    }
}
