package com.livetracking.simulator.messaging;

import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.Queues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the three durable queues the simulator consumes ({@code simulator.vehicle.created},
 * {@code simulator.vehicle.deleted}, {@code simulator.ride.started}) and binds each to the shared topic exchange
 * with the matching routing key. They are read by {@link SimulatorEventListener}.
 */
@Configuration
public class SimulatorQueues {

    /**
     * Creates the configuration; Spring instantiates it once at startup.
     */
    public SimulatorQueues() {
    }

    /**
     * Declares the queue that receives vehicle-created events.
     *
     * @return a durable queue named {@link Queues#SIMULATOR_VEHICLE_CREATED}
     */
    @Bean
    Queue simulatorVehicleCreatedQueue() {
        return new Queue(Queues.SIMULATOR_VEHICLE_CREATED, true);
    }

    /**
     * Binds the vehicle-created queue to the exchange.
     *
     * @param simulatorVehicleCreatedQueue queue to bind; not {@code null}
     * @param eventsExchange               exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#VEHICLE_CREATED}
     */
    @Bean
    Binding simulatorVehicleCreatedBinding(Queue simulatorVehicleCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorVehicleCreatedQueue).to(eventsExchange).with(Events.VEHICLE_CREATED);
    }

    /**
     * Declares the queue that receives vehicle-deleted events.
     *
     * @return a durable queue named {@link Queues#SIMULATOR_VEHICLE_DELETED}
     */
    @Bean
    Queue simulatorVehicleDeletedQueue() {
        return new Queue(Queues.SIMULATOR_VEHICLE_DELETED, true);
    }

    /**
     * Binds the vehicle-deleted queue to the exchange.
     *
     * @param simulatorVehicleDeletedQueue queue to bind; not {@code null}
     * @param eventsExchange               exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#VEHICLE_DELETED}
     */
    @Bean
    Binding simulatorVehicleDeletedBinding(Queue simulatorVehicleDeletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorVehicleDeletedQueue).to(eventsExchange).with(Events.VEHICLE_DELETED);
    }

    /**
     * Declares the queue that receives ride-started events.
     *
     * @return a durable queue named {@link Queues#SIMULATOR_RIDE_STARTED}
     */
    @Bean
    Queue simulatorRideStartedQueue() {
        return new Queue(Queues.SIMULATOR_RIDE_STARTED, true);
    }

    /**
     * Binds the ride-started queue to the exchange.
     *
     * @param simulatorRideStartedQueue queue to bind; not {@code null}
     * @param eventsExchange            exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#RIDE_STARTED}
     */
    @Bean
    Binding simulatorRideStartedBinding(Queue simulatorRideStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorRideStartedQueue).to(eventsExchange).with(Events.RIDE_STARTED);
    }
}
