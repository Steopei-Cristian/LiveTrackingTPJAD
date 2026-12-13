package com.livetracking.simulator.state;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.RideCompletedEvent;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class SimulatorEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public SimulatorEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void simulatorStarted(SimulatorStartedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.SIMULATOR_STARTED, event);
    }

    public void position(GpsPositionEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.GPS_POSITION, event);
    }

    public void rideCompleted(RideCompletedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, event);
    }
}
