package com.livetracking.gateway;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.common.ErrorResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPublicKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.gateway.config.GlobalCorsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

/**
 * Reactive security of the gateway. The gateway is a resource server: it verifies the RS256 JWT issued by auth-service
 * with the public key (the private key never leaves auth-service) and answers 401 with an {@link ErrorResponse} body
 * when the token is missing or invalid. Only the login, the health check, WebSocket handshakes and CORS preflight
 * requests are public. The gateway does not check roles; each downstream service does.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** The body of every 401 response, the same error shape all services use. */
    private static final ErrorResponse UNAUTHORIZED_BODY = new ErrorResponse(401, "Log in to continue.");

    /** Creates the configuration class; Spring instantiates it, it holds no state. */
    public SecurityConfig() {}

    /**
     * Builds the filter chain: CSRF, HTTP Basic and form login are off (the API is stateless and token based), CORS
     * follows the gateway's globalcors settings, OPTIONS requests and {@code /api/auth/login}, {@code /actuator/health}
     * and {@code /ws/**} are public, everything else requires a valid JWT.
     * The WebSocket handshake is public because browsers cannot send an Authorization header on it; tracking-service
     * authenticates the STOMP CONNECT frame itself.
     *
     * @param http                 the reactive security builder provided by Spring
     * @param objectMapper         serialises the 401 error body
     * @param globalCorsProperties the allowed origins, methods and headers read from {@code spring.cloud.gateway.globalcors}
     * @return the configured filter chain
     */
    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http, ObjectMapper objectMapper, GlobalCorsProperties globalCorsProperties) {
        ServerAuthenticationEntryPoint entryPoint = unauthorizedEntryPoint(objectMapper);
        UrlBasedCorsConfigurationSource corsSource = new UrlBasedCorsConfigurationSource();
        corsSource.setCorsConfigurations(globalCorsProperties.getCorsConfigurations());
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsSource))
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()
                        .pathMatchers("/api/auth/login", "/actuator/health", "/ws/**")
                        .permitAll()
                        .anyExchange()
                        .authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(entryPoint))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()).authenticationEntryPoint(entryPoint))
                .build();
    }

    /**
     * Creates the decoder that verifies a token's RS256 signature with auth-service's public key. Skipped when another
     * decoder bean exists (tests supply their own).
     *
     * @param publicKeyLocation location of the X.509 PEM public key, from {@code jwt.public-key-location} (JWT_PUBLIC_KEY)
     * @return the decoder used by the resource server
     * @throws IOException if the key file cannot be read
     */
    @Bean
    @ConditionalOnMissingBean
    public ReactiveJwtDecoder reactiveJwtDecoder(@Value("${jwt.public-key-location}") Resource publicKeyLocation)
            throws IOException {
        RSAPublicKey publicKey;
        try (InputStream in = publicKeyLocation.getInputStream()) {
            publicKey = RsaKeyConverters.x509().convert(in);
        }
        return NimbusReactiveJwtDecoder.withPublicKey(publicKey).build();
    }

    /**
     * Builds the handler that answers an unauthenticated request with 401 and the standard JSON error body.
     *
     * @param objectMapper serialises {@link ErrorResponse}; if it fails, a hand-written equivalent body is sent
     * @return the entry point used for missing and invalid tokens
     */
    private ServerAuthenticationEntryPoint unauthorizedEntryPoint(ObjectMapper objectMapper) {
        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(UNAUTHORIZED_BODY);
        } catch (JsonProcessingException ex) {
            payload = "{\"status\":401,\"message\":\"Log in to continue.\"}".getBytes(StandardCharsets.UTF_8);
        }
        byte[] body = payload;
        return (exchange, authException) -> {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            DataBuffer buffer = response.bufferFactory().wrap(body);
            return response.writeWith(Mono.just(buffer));
        };
    }
}
