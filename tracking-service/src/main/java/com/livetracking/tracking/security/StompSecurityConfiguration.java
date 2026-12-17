package com.livetracking.tracking.security;

import com.livetracking.contracts.api.tracking.Topics;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class StompSecurityConfiguration implements WebSocketMessageBrokerConfigurer {
    private final JwtDecoder decoder;
    private final JwtAuthenticationConverter authenticationConverter;

    public StompSecurityConfiguration(JwtDecoder decoder, JwtAuthenticationConverter authenticationConverter) {
        this.decoder = decoder;
        this.authenticationConverter = authenticationConverter;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins("http://localhost:3000", "http://localhost:5173");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new JwtStompInterceptor(decoder, authenticationConverter));
    }

    static final class JwtStompInterceptor implements ChannelInterceptor {
        private final JwtDecoder decoder;
        private final JwtAuthenticationConverter converter;

        JwtStompInterceptor(JwtDecoder decoder, JwtAuthenticationConverter converter) {
            this.decoder = decoder;
            this.converter = converter;
        }

        @Override
        public Message<?> preSend(Message<?> message, MessageChannel channel) {
            var accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
            if (accessor == null) return message;
            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                String authorization = accessor.getFirstNativeHeader("Authorization");
                if (authorization == null) authorization = accessor.getFirstNativeHeader("authorization");
                if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
                    throw new BadCredentialsException("A bearer token is required.");
                }
                try {
                    Jwt jwt = decoder.decode(authorization.substring(7));
                    AbstractAuthenticationToken authentication = converter.convert(jwt);
                    if (authentication == null) throw new BadCredentialsException("The token is invalid.");
                    accessor.setUser(authentication);
                } catch (BadCredentialsException exception) {
                    throw exception;
                } catch (RuntimeException exception) {
                    throw new BadCredentialsException("The token is invalid.", exception);
                }
            } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                authorizeSubscription(accessor);
            }
            return message;
        }

        private void authorizeSubscription(StompHeaderAccessor accessor) {
            var principal = accessor.getUser();
            String destination = accessor.getDestination();
            if (!(principal instanceof AbstractAuthenticationToken authentication) || destination == null) {
                throw new AccessDeniedException("A valid authenticated subscription is required.");
            }
            boolean dispatcher = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_DISPATCHER"));
            boolean driver = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_DRIVER"));
            if (dispatcher && Topics.POSITIONS.equals(destination)) return;
            if (dispatcher && Topics.NOTIFICATIONS.equals(destination)) return;
            if (driver) {
                try {
                    if (Topics.driver(java.util.UUID.fromString(authentication.getName())).equals(destination)) return;
                } catch (IllegalArgumentException ignored) {
                    throw new AccessDeniedException("The driver identity is invalid.");
                }
            }
            throw new AccessDeniedException("You cannot subscribe to this destination.");
        }
    }
}
