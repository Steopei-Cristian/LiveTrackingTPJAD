package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Queues;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class SimulatorStartedListener {

    private final RideResetService rideResetService;

    public SimulatorStartedListener(RideResetService rideResetService) {
        this.rideResetService = rideResetService;
    }

    @RabbitListener(queues = Queues.FLEET_SIMULATOR_STARTED)
    public void onSimulatorStarted(SimulatorStartedEvent event) {
        rideResetService.resetInProgressRides();
    }
}
