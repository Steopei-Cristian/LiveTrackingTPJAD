package com.livetracking.fleet.ride;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.RideStartedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RideEvents {

    private final RabbitTemplate rabbitTemplate;

    public RideEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStarted(RideStartedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.RIDE_STARTED, event);
    }
}
