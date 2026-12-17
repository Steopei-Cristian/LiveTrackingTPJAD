package com.livetracking.simulator.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.event.Events;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Shared wiring: every service publishes to and binds from one topic exchange, with JSON bodies. The simulator
 * publishes GPS, ride-completed and simulator-started events to it; its own queues are declared in
 * {@link SimulatorQueues}.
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
     * @param objectMapper application Jackson mapper, so events use the same date and UUID formats as every other
     *                     service; not {@code null}
     * @return the JSON message converter
     */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
