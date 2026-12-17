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

/**
 * Configures the STOMP-over-WebSocket endpoint {@code /ws} and its in-memory broker, and secures it: the JWT is
 * read from the {@code Authorization} header of the STOMP CONNECT frame, and each SUBSCRIBE is checked against the
 * caller's role. Dispatchers may subscribe to {@code /topic/positions} and {@code /topic/notifications}; a driver
 * only to their own {@code /topic/drivers/{userId}}. Clients send nothing to the server (no {@code /app}
 * handlers); the server pushes from {@code TrackingDataService} and {@code TrackingEventListener}.
 */
@Configuration
@EnableWebSocketMessageBroker
public class StompSecurityConfiguration implements WebSocketMessageBrokerConfigurer {
    /** Verifies the signature and expiry of the token sent on CONNECT. */
    private final JwtDecoder decoder;
    /** Turns the decoded token into an authentication carrying the {@code ROLE_*} authority. */
    private final JwtAuthenticationConverter authenticationConverter;

    /**
     * Creates the configuration.
     *
     * @param decoder                 JWT decoder shared with the HTTP security; not {@code null}
     * @param authenticationConverter converter shared with the HTTP security; not {@code null}
     */
    public StompSecurityConfiguration(JwtDecoder decoder, JwtAuthenticationConverter authenticationConverter) {
        this.decoder = decoder;
        this.authenticationConverter = authenticationConverter;
    }

    /**
     * Enables the simple in-memory broker for {@code /topic} destinations.
     *
     * @param registry broker registry supplied by Spring; not {@code null}
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    /**
     * Registers the {@code /ws} endpoint, open to the two local frontend origins.
     *
     * @param registry endpoint registry supplied by Spring; not {@code null}
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOrigins("http://localhost:3000", "http://localhost:5173");
    }

    /**
     * Installs the authentication and subscription interceptor on every frame received from clients.
     *
     * @param registration inbound channel registration supplied by Spring; not {@code null}
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new JwtStompInterceptor(decoder, authenticationConverter));
    }

    /**
     * Channel interceptor that authenticates STOMP CONNECT frames and authorises SUBSCRIBE frames. Failures are
     * thrown as security exceptions, which makes Spring answer with a STOMP ERROR frame and close the session.
     */
    static final class JwtStompInterceptor implements ChannelInterceptor {
        /** Verifies the token sent on CONNECT. */
        private final JwtDecoder decoder;
        /** Converts the decoded token into an authentication with role authorities. */
        private final JwtAuthenticationConverter converter;

        /**
         * Creates the interceptor.
         *
         * @param decoder   JWT decoder; not {@code null}
         * @param converter JWT-to-authentication converter; not {@code null}
         */
        JwtStompInterceptor(JwtDecoder decoder, JwtAuthenticationConverter converter) {
            this.decoder = decoder;
            this.converter = converter;
        }

        /**
         * Authenticates CONNECT frames and authorises SUBSCRIBE frames; every other frame passes unchanged.
         *
         * @param message the inbound frame; not {@code null}
         * @param channel the channel it travels on; not {@code null}
         * @return the same message, unchanged, when it is allowed
         * @throws BadCredentialsException if a CONNECT frame has no {@code Bearer} token or the token is invalid,
         *                                 expired or yields no authentication
         * @throws AccessDeniedException   if a SUBSCRIBE frame targets a destination the caller's role may not read
         */
        @Override
        public Message<?> preSend(Message<?> message, MessageChannel channel) {
            var accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
            if (accessor == null) return message;
            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                // Browsers cannot set headers on the WebSocket handshake, so the token travels as a STOMP native
                // header; the header name may arrive in either case depending on the client library.
                String authorization = accessor.getFirstNativeHeader("Authorization");
                if (authorization == null) authorization = accessor.getFirstNativeHeader("authorization");
                if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
                    throw new BadCredentialsException("A bearer token is required.");
                }
                try {
                    Jwt jwt = decoder.decode(authorization.substring(7));
                    AbstractAuthenticationToken authentication = converter.convert(jwt);
                    if (authentication == null) throw new BadCredentialsException("The token is invalid.");
                    // The user is stored on the session, so later SUBSCRIBE frames can read it.
                    accessor.setUser(authentication);
                } catch (BadCredentialsException exception) {
                    throw exception;
                } catch (RuntimeException exception) {
                    // Decoder failures (bad signature, expired) are mapped to one uniform authentication error.
                    throw new BadCredentialsException("The token is invalid.", exception);
                }
            } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                authorizeSubscription(accessor);
            }
            return message;
        }

        /**
         * Applies the subscription rules to one SUBSCRIBE frame.
         *
         * @param accessor header accessor of the frame, carrying the session user and the destination; not
         *                 {@code null}
         * @throws AccessDeniedException if the session has no authenticated user or the frame has no destination,
         *                               the driver's user id is not a UUID, or the role may not read the destination
         */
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
            // Subscription rules: dispatchers see all trucks and the notification feed; a driver sees only the
            // topic named after their own user id, so one driver cannot watch another's truck. Anything else is
            // denied by falling through to the exception below.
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
