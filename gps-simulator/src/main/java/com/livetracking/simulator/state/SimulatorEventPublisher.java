package com.livetracking.simulator.state;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.RideCompletedEvent;
import com.livetracking.contracts.event.SimulatorStartedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes the simulator's events to the shared RabbitMQ topic exchange ({@link Events#EXCHANGE}) as JSON. Each
 * method uses the routing key of its event type; the consumers are tracking-service (positions, completion,
 * restart) and fleet-service (completion, restart).
 */
@Component
public class SimulatorEventPublisher {

    /** Template configured with the JSON converter of {@code RabbitConfig}. */
    private final RabbitTemplate rabbitTemplate;

    /**
     * Creates the publisher.
     *
     * @param rabbitTemplate Spring AMQP template used to send messages; not {@code null}
     */
    public SimulatorEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Announces that the simulator has started and loaded its fleet.
     *
     * @param event the started event with its timestamp; not {@code null}
     * @throws org.springframework.amqp.AmqpException if the broker is unreachable or the message cannot be sent
     */
    public void simulatorStarted(SimulatorStartedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.SIMULATOR_STARTED, event);
    }

    /**
     * Publishes the position of one vehicle.
     *
     * @param event the GPS fix; not {@code null}
     * @throws org.springframework.amqp.AmqpException if the broker is unreachable or the message cannot be sent
     */
    public void position(GpsPositionEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.GPS_POSITION, event);
    }

    /**
     * Announces that a vehicle has reached the end of its ride's route.
     *
     * @param event the completion event naming the ride; not {@code null}
     * @throws org.springframework.amqp.AmqpException if the broker is unreachable or the message cannot be sent
     */
    public void rideCompleted(RideCompletedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_COMPLETED, event);
    }
}
