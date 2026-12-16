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

/** Shared wiring: every service publishes to and binds from one topic exchange, with JSON bodies. */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(Events.EXCHANGE, true, false);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean public Queue gpsPositionQueue() { return QueueBuilder.durable(Queues.TRACKING_GPS_POSITION).build(); }
    @Bean public Queue vehicleDeletedQueue() { return QueueBuilder.durable(Queues.TRACKING_VEHICLE_DELETED).build(); }
    @Bean public Queue rideStartedQueue() { return QueueBuilder.durable(Queues.TRACKING_RIDE_STARTED).build(); }
    @Bean public Queue rideCompletedQueue() { return QueueBuilder.durable(Queues.TRACKING_RIDE_COMPLETED).build(); }
    @Bean public Queue simulatorStartedQueue() { return QueueBuilder.durable(Queues.TRACKING_SIMULATOR_STARTED).build(); }
    @Bean public Queue notificationCreatedQueue() { return QueueBuilder.durable(Queues.TRACKING_NOTIFICATION_CREATED).build(); }

    @Bean public Binding gpsPositionBinding(@Qualifier("gpsPositionQueue") Queue gpsPositionQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(gpsPositionQueue).to(eventsExchange).with(Events.GPS_POSITION);
    }
    @Bean public Binding vehicleDeletedBinding(@Qualifier("vehicleDeletedQueue") Queue vehicleDeletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(vehicleDeletedQueue).to(eventsExchange).with(Events.VEHICLE_DELETED);
    }
    @Bean public Binding rideStartedBinding(@Qualifier("rideStartedQueue") Queue rideStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideStartedQueue).to(eventsExchange).with(Events.RIDE_STARTED);
    }
    @Bean public Binding rideCompletedBinding(@Qualifier("rideCompletedQueue") Queue rideCompletedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(rideCompletedQueue).to(eventsExchange).with(Events.RIDE_COMPLETED);
    }
    @Bean public Binding simulatorStartedBinding(@Qualifier("simulatorStartedQueue") Queue simulatorStartedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(simulatorStartedQueue).to(eventsExchange).with(Events.SIMULATOR_STARTED);
    }
    @Bean public Binding notificationCreatedBinding(@Qualifier("notificationCreatedQueue") Queue notificationCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(notificationCreatedQueue).to(eventsExchange).with(Events.NOTIFICATION_CREATED);
    }
}
