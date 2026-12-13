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

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final ErrorResponse UNAUTHORIZED_BODY = new ErrorResponse(401, "Log in to continue.");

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
