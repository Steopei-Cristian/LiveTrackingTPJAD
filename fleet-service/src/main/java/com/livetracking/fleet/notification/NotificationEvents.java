package com.livetracking.fleet.notification;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes {@code notification.created} to RabbitMQ once the transaction that stored the notification commits.
 *
 * <p>tracking-service consumes the message from {@code trucks.events} and pushes it to dispatchers over
 * WebSocket. Publishing after commit avoids announcing a notification that a rollback later discards.
 */
@Component
public class NotificationEvents {

    /** Template used to send messages to the exchange. */
    private final RabbitTemplate rabbitTemplate;

    /**
     * Creates the publisher.
     *
     * @param rabbitTemplate RabbitMQ template configured with the JSON converter; must not be null
     */
    public NotificationEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Sends {@code notification.created} after the storing transaction commits.
     *
     * @param stored the in-process event carrying the stored notification
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStored(NotificationStored stored) {
        rabbitTemplate.convertAndSend(
                Events.EXCHANGE, Events.NOTIFICATION_CREATED, new NotificationCreatedEvent(stored.notification()));
    }
}
