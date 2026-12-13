package com.livetracking.simulator.messaging;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.Queues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SimulatorQueues {

    @Bean
    Queue simulatorVehicleCreatedQueue() {
        return new Queue(Queues.SIMULATOR_VEHICLE_CREATED, true);
    }

    @Bean
    Binding simulatorVehicleCreatedBinding(Queue simulatorVehicleCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorVehicleCreatedQueue).to(eventsExchange).with(Events.VEHICLE_CREATED);
    }

    @Bean
    Queue simulatorVehicleDeletedQueue() {
        return new Queue(Queues.SIMULATOR_VEHICLE_DELETED, true);
    }

    @Bean
    Binding simulatorVehicleDeletedBinding(Queue simulatorVehicleDeletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorVehicleDeletedQueue).to(eventsExchange).with(Events.VEHICLE_DELETED);
    }

    @Bean
    Queue simulatorRideStartedQueue() {
        return new Queue(Queues.SIMULATOR_RIDE_STARTED, true);
    }

    @Bean
    Binding simulatorRideStartedBinding(Queue simulatorRideStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorRideStartedQueue).to(eventsExchange).with(Events.RIDE_STARTED);
    }
}
