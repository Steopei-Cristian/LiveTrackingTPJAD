package com.livetracking.fleet.notification;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NotificationEvents {

    private final RabbitTemplate rabbitTemplate;

    public NotificationEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStored(NotificationStored stored) {
        rabbitTemplate.convertAndSend(
                Events.EXCHANGE, Events.NOTIFICATION_CREATED, new NotificationCreatedEvent(stored.notification()));
    }
}
