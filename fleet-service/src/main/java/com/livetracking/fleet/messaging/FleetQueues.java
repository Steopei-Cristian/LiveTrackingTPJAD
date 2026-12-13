package com.livetracking.fleet.messaging;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.Queues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FleetQueues {

    @Bean
    public Queue rideCompletedQueue() {
        return QueueBuilder.durable(Queues.FLEET_RIDE_COMPLETED).build();
    }

    @Bean
    public Binding rideCompletedBinding(Queue rideCompletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideCompletedQueue).to(eventsExchange).with(Events.RIDE_COMPLETED);
    }

    @Bean
    public Queue simulatorStartedQueue() {
        return QueueBuilder.durable(Queues.FLEET_SIMULATOR_STARTED).build();
    }

    @Bean
    public Binding simulatorStartedBinding(Queue simulatorStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorStartedQueue).to(eventsExchange).with(Events.SIMULATOR_STARTED);
    }
}
