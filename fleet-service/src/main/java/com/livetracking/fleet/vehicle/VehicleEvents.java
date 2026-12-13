package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.VehicleCreatedEvent;
import com.livetracking.contracts.event.VehicleDeletedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class VehicleEvents {

    private final RabbitTemplate rabbitTemplate;

    public VehicleEvents(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreated(VehicleCreatedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.VEHICLE_CREATED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDeleted(VehicleDeletedEvent event) {
        rabbitTemplate.convertAndSend(Events.EXCHANGE, Events.VEHICLE_DELETED, event);
    }
}
