package com.livetracking.tracking.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.event.Events;
import com.livetracking.contracts.event.Queues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

/**
 * Shared wiring: every service publishes to and binds from one topic exchange, with JSON bodies.
 *
 * <p>tracking-service declares one durable queue per event type it consumes (GPS position, vehicle deleted, ride
 * started, ride completed, simulator started, notification created) and binds each to the exchange with the
 * matching routing key. Declaration is idempotent, so the queues exist whichever service starts first.
 */
@Configuration
public class RabbitConfig {

    /**
     * Creates the configuration; Spring instantiates it once at startup.
     */
    public RabbitConfig() {
    }

    /**
     * Declares the topic exchange shared by all services.
     *
     * @return a durable, non-auto-delete topic exchange named by {@link Events#EXCHANGE}
     */
    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(Events.EXCHANGE, true, false);
    }

    /**
     * Provides the converter that serialises message bodies as JSON.
     *
     * @param objectMapper application Jackson mapper, so events use the same date and UUID formats as the REST API;
     *                     not {@code null}
     * @return the JSON message converter
     */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    /**
     * Declares the queue that receives GPS fixes.
     *
     * @return a durable queue named {@link Queues#TRACKING_GPS_POSITION}
     */
    @Bean public Queue gpsPositionQueue() { return QueueBuilder.durable(Queues.TRACKING_GPS_POSITION).build(); }

    /**
     * Declares the queue that receives vehicle-deleted events.
     *
     * @return a durable queue named {@link Queues#TRACKING_VEHICLE_DELETED}
     */
    @Bean public Queue vehicleDeletedQueue() { return QueueBuilder.durable(Queues.TRACKING_VEHICLE_DELETED).build(); }

    /**
     * Declares the queue that receives ride-started events.
     *
     * @return a durable queue named {@link Queues#TRACKING_RIDE_STARTED}
     */
    @Bean public Queue rideStartedQueue() { return QueueBuilder.durable(Queues.TRACKING_RIDE_STARTED).build(); }

    /**
     * Declares the queue that receives ride-completed events.
     *
     * @return a durable queue named {@link Queues#TRACKING_RIDE_COMPLETED}
     */
    @Bean public Queue rideCompletedQueue() { return QueueBuilder.durable(Queues.TRACKING_RIDE_COMPLETED).build(); }

    /**
     * Declares the queue that receives simulator-started events.
     *
     * @return a durable queue named {@link Queues#TRACKING_SIMULATOR_STARTED}
     */
    @Bean public Queue simulatorStartedQueue() { return QueueBuilder.durable(Queues.TRACKING_SIMULATOR_STARTED).build(); }

    /**
     * Declares the queue that receives notification-created events.
     *
     * @return a durable queue named {@link Queues#TRACKING_NOTIFICATION_CREATED}
     */
    @Bean public Queue notificationCreatedQueue() { return QueueBuilder.durable(Queues.TRACKING_NOTIFICATION_CREATED).build(); }

    /**
     * Binds the GPS queue to the exchange.
     *
     * @param gpsPositionQueue queue to bind; not {@code null}
     * @param eventsExchange   exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#GPS_POSITION}
     */
    @Bean public Binding gpsPositionBinding(@Qualifier("gpsPositionQueue") Queue gpsPositionQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(gpsPositionQueue).to(eventsExchange).with(Events.GPS_POSITION);
    }

    /**
     * Binds the vehicle-deleted queue to the exchange.
     *
     * @param vehicleDeletedQueue queue to bind; not {@code null}
     * @param eventsExchange      exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#VEHICLE_DELETED}
     */
    @Bean public Binding vehicleDeletedBinding(@Qualifier("vehicleDeletedQueue") Queue vehicleDeletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(vehicleDeletedQueue).to(eventsExchange).with(Events.VEHICLE_DELETED);
    }

    /**
     * Binds the ride-started queue to the exchange.
     *
     * @param rideStartedQueue queue to bind; not {@code null}
     * @param eventsExchange   exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#RIDE_STARTED}
     */
    @Bean public Binding rideStartedBinding(@Qualifier("rideStartedQueue") Queue rideStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideStartedQueue).to(eventsExchange).with(Events.RIDE_STARTED);
    }

    /**
     * Binds the ride-completed queue to the exchange.
     *
     * @param rideCompletedQueue queue to bind; not {@code null}
     * @param eventsExchange     exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#RIDE_COMPLETED}
     */
    @Bean public Binding rideCompletedBinding(@Qualifier("rideCompletedQueue") Queue rideCompletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideCompletedQueue).to(eventsExchange).with(Events.RIDE_COMPLETED);
    }

    /**
     * Binds the simulator-started queue to the exchange.
     *
     * @param simulatorStartedQueue queue to bind; not {@code null}
     * @param eventsExchange        exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#SIMULATOR_STARTED}
     */
    @Bean public Binding simulatorStartedBinding(@Qualifier("simulatorStartedQueue") Queue simulatorStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorStartedQueue).to(eventsExchange).with(Events.SIMULATOR_STARTED);
    }

    /**
     * Binds the notification-created queue to the exchange.
     *
     * @param notificationCreatedQueue queue to bind; not {@code null}
     * @param eventsExchange           exchange to bind to; not {@code null}
     * @return the binding for routing key {@link Events#NOTIFICATION_CREATED}
     */
    @Bean public Binding notificationCreatedBinding(@Qualifier("notificationCreatedQueue") Queue notificationCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(notificationCreatedQueue).to(eventsExchange).with(Events.NOTIFICATION_CREATED);
    }
}
