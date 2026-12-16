package com.livetracking.tracking.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class JwtStompInterceptorTest {
    private final JwtDecoder decoder = Mockito.mock(JwtDecoder.class);
    private final MessageChannel channel = Mockito.mock(MessageChannel.class);
    private final JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    private StompSecurityConfiguration.JwtStompInterceptor interceptor;
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        converter.setJwtGrantedAuthoritiesConverter(jwt -> List.of(
                new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("role"))));
        interceptor = new StompSecurityConfiguration.JwtStompInterceptor(decoder, converter);
    }

    @Test
    void authenticatesConnectFromBearerHeader() {
        when(decoder.decode("signed-token")).thenReturn(jwt("DRIVER"));
        var accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer signed-token");

        Message<?> result = interceptor.preSend(message(accessor), channel);

        assertThat(StompHeaderAccessor.wrap(result).getUser()).isInstanceOf(JwtAuthenticationToken.class);
        assertThat(StompHeaderAccessor.wrap(result).getUser().getName()).isEqualTo(userId.toString());
    }

    @Test
    void rejectsConnectWithoutBearerToken() {
        var accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        assertThatThrownBy(() -> interceptor.preSend(message(accessor), channel))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsInvalidToken() {
        when(decoder.decode("bad")).thenThrow(new org.springframework.security.oauth2.jwt.JwtException("bad"));
        var accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("authorization", "Bearer bad");
        assertThatThrownBy(() -> interceptor.preSend(message(accessor), channel))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void driverCanOnlySubscribeToTheirOwnDestination() {
        var own = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        own.setUser(authentication("DRIVER"));
        own.setDestination("/topic/drivers/" + userId);
        interceptor.preSend(message(own), channel);

        var other = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        other.setUser(authentication("DRIVER"));
        other.setDestination("/topic/drivers/" + UUID.randomUUID());
        assertThatThrownBy(() -> interceptor.preSend(message(other), channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void dispatcherCanSubscribeToGlobalPositionsButDriverCannot() {
        var dispatcher = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        dispatcher.setUser(authentication("DISPATCHER"));
        dispatcher.setDestination("/topic/positions");
        interceptor.preSend(message(dispatcher), channel);

        var driver = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        driver.setUser(authentication("DRIVER"));
        driver.setDestination("/topic/positions");
        assertThatThrownBy(() -> interceptor.preSend(message(driver), channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void dispatcherMaySubscribeToNotifications() {
        var dispatcher = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        dispatcher.setUser(authentication("DISPATCHER"));
        dispatcher.setDestination("/topic/notifications");

        Message<?> result = interceptor.preSend(message(dispatcher), channel);

        assertThat(result).isNotNull();
    }

    @Test
    void driverIsRefusedNotifications() {
        var driver = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        driver.setUser(authentication("DRIVER"));
        driver.setDestination("/topic/notifications");

        assertThatThrownBy(() -> interceptor.preSend(message(driver), channel))
                .isInstanceOf(AccessDeniedException.class);
    }

    private JwtAuthenticationToken authentication(String role) {
        return (JwtAuthenticationToken) converter.convert(jwt(role));
    }

    private Jwt jwt(String role) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject(userId.toString())
                .claim("role", role)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();
    }

    private Message<byte[]> message(StompHeaderAccessor accessor) {
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
