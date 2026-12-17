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

/**
 * Declares the RabbitMQ queues that fleet-service consumes and binds them to the {@code trucks.events} exchange.
 *
 * <p>fleet-service owns two queues: {@code fleet.ride.completed} (bound to {@code ride.completed}) and
 * {@code fleet.simulator.started} (bound to {@code simulator.started}). Both are durable, so messages sent while
 * the service is down are kept.
 */
@Configuration
public class FleetQueues {

    /** Creates the configuration; Spring instantiates it. */
    public FleetQueues() {}

    /**
     * Declares the queue that receives completed-ride messages.
     *
     * @return the durable queue {@code fleet.ride.completed}
     */
    @Bean
    public Queue rideCompletedQueue() {
        return QueueBuilder.durable(Queues.FLEET_RIDE_COMPLETED).build();
    }

    /**
     * Routes {@code ride.completed} events from the exchange to {@link #rideCompletedQueue()}.
     *
     * @param rideCompletedQueue the queue to bind
     * @param eventsExchange the shared topic exchange, declared in {@link RabbitConfig}
     * @return the binding with routing key {@code ride.completed}
     */
    @Bean
    public Binding rideCompletedBinding(Queue rideCompletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideCompletedQueue).to(eventsExchange).with(Events.RIDE_COMPLETED);
    }

    /**
     * Declares the queue that receives simulator-started messages.
     *
     * @return the durable queue {@code fleet.simulator.started}
     */
    @Bean
    public Queue simulatorStartedQueue() {
        return QueueBuilder.durable(Queues.FLEET_SIMULATOR_STARTED).build();
    }

    /**
     * Routes {@code simulator.started} events from the exchange to {@link #simulatorStartedQueue()}.
     *
     * @param simulatorStartedQueue the queue to bind
     * @param eventsExchange the shared topic exchange, declared in {@link RabbitConfig}
     * @return the binding with routing key {@code simulator.started}
     */
    @Bean
    public Binding simulatorStartedBinding(Queue simulatorStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorStartedQueue).to(eventsExchange).with(Events.SIMULATOR_STARTED);
    }
}
