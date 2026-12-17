package com.livetracking.fleet.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.event.Events;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Shared wiring: every service publishes to and binds from one topic exchange, with JSON bodies. */
@Configuration
public class RabbitConfig {

    /** Creates the configuration; Spring instantiates it. */
    public RabbitConfig() {}

    /**
     * Declares the shared topic exchange {@code trucks.events} that carries every event of the system.
     *
     * @return a durable, non-auto-delete topic exchange
     */
    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(Events.EXCHANGE, true, false);
    }

    /**
     * Makes RabbitMQ messages JSON, using the application's Jackson mapper.
     *
     * @param objectMapper Jackson mapper shared with the rest of the service
     * @return the converter used by {@code RabbitTemplate} and the {@code @RabbitListener} containers
     */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
