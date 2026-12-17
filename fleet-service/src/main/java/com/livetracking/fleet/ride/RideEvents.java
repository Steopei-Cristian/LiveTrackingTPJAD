package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.RideStartedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes the {@code ride.started} event to RabbitMQ once the transaction that started the ride has committed.
 *
 * <p>{@link DriverRideService} raises an in-process Spring event; this class forwards it to the topic exchange
 * {@code trucks.events}, where the gps-simulator (which then drives the truck) and tracking-service consume it.
 */
@Component
public class RideEvents {

    /** Template used to send messages to the exchange. */
    private final RabbitTemplate rabbitTemplate;

    /**
     * Creates the publisher.
     *
     * @param rabbitTemplate RabbitMQ template configured with the JSON converter; must not be null
     */
    public RideEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Sends {@code ride.started} after the starting transaction commits, so the simulator never moves a truck
     * for a ride whose start was rolled back.
     *
     * @param event the started ride with its vehicle, driver user id and planned route
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStarted(RideStartedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_STARTED, event);
    }
}
