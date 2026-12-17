package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes vehicle lifecycle events to RabbitMQ once the database transaction that caused them has committed.
 *
 * <p>{@link VehicleService} raises in-process Spring events inside its transaction; this class forwards them to
 * the topic exchange {@code trucks.events}, where the gps-simulator and tracking-service consume them. Publishing
 * only after commit means no consumer hears about a vehicle that a rollback later erases.
 */
@Component
public class VehicleEvents {

    /** Template used to send messages to the exchange. */
    private final RabbitTemplate rabbitTemplate;

    /**
     * Creates the publisher.
     *
     * @param rabbitTemplate RabbitMQ template configured with the JSON converter; must not be null
     */
    public VehicleEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Sends {@code vehicle.created} after the creating transaction commits.
     *
     * @param event the created vehicle with its depot coordinates
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreated(VehicleCreatedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.VEHICLE_CREATED, event);
    }

    /**
     * Sends {@code vehicle.deleted} after the deleting transaction commits.
     *
     * @param event the id of the deleted vehicle
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDeleted(VehicleDeletedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.VEHICLE_DELETED, event);
    }
}
