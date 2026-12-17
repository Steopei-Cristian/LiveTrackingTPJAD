package com.livetracking.fleet.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.api.auth.JwtClaims;
import com.livetracking.contracts.common.ErrorResponse;
import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Security of fleet-service: stateless JWT resource server with role-based access to the {@code /api} endpoints.
 *
 * <p>Tokens are issued by auth-service and verified here with its RSA public key (property
 * {@code jwt.public-key-location}, environment variable {@code JWT_PUBLIC_KEY}). The role comes from the token's
 * role claim. Access rules, first match wins: {@code /internal/**} and {@code /actuator/health} are open (the
 * gateway never routes them); {@code GET /api/rides/current}, {@code GET /api/rides/history},
 * {@code POST /api/rides/{id}/start} and {@code GET /api/stats/me} need {@code DRIVER}; vehicles, drivers, fleet
 * summary, all other rides endpoints, {@code /api/stats} and notifications need {@code DISPATCHER}; any other
 * {@code /api/**} path needs only authentication; everything else is denied. Failures return the JSON
 * {@link ErrorResponse}: 401 when not logged in, 403 when the role is wrong.
 */
@Configuration
public class SecurityConfig {

    /** Creates the configuration; Spring instantiates it. */
    public SecurityConfig() {}

    /**
     * Defines the HTTP security rules.
     *
     * @param http Spring Security's builder for the filter chain
     * @param jwtAuthenticationConverter converter that maps the JWT role claim to granted authorities
     * @param objectMapper Jackson mapper used to write the JSON error bodies
     * @return the configured filter chain, with CSRF and sessions disabled
     * @throws Exception when Spring Security fails to build the chain
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            ObjectMapper objectMapper)
            throws Exception {
        AuthenticationEntryPoint entryPoint = (request, response, authException) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(
                    response.getOutputStream(), new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), "Log in to continue."));
        };
        AccessDeniedHandler accessDeniedHandler = (request, response, accessDeniedException) -> {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(
                    response.getOutputStream(),
                    new ErrorResponse(HttpStatus.FORBIDDEN.value(), "You do not have permission to perform this action."));
        };

        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/internal/**", "/actuator/health")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/rides/current", "/api/rides/history")
                        .hasRole("DRIVER")
                        .requestMatchers(HttpMethod.POST, "/api/rides/*/start")
                        .hasRole("DRIVER")
                        .requestMatchers(HttpMethod.GET, "/api/stats/me")
                        .hasRole("DRIVER")
                        .requestMatchers("/api/vehicles/**", "/api/drivers/**", "/api/fleet/**", "/api/rides/**",
                                "/api/stats", "/api/notifications/**")
                        .hasRole("DISPATCHER")
                        .requestMatchers("/api/**")
                        .authenticated()
                        .anyRequest()
                        .denyAll())
                .exceptionHandling(
                        ex -> ex.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDeniedHandler))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }

    /**
     * Maps the role claim of the JWT to a Spring authority named {@code ROLE_<role>}.
     *
     * @return the converter used when authenticating bearer tokens
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName(JwtClaims.ROLE);
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    /**
     * Creates the decoder that verifies JWT signatures with auth-service's public key; skipped when another
     * decoder bean exists (tests).
     *
     * @param publicKeyLocation location of the X.509 PEM public key, from {@code jwt.public-key-location}
     * @return a decoder that validates tokens signed by auth-service
     * @throws IOException when the key resource cannot be read
     */
    @Bean
    @ConditionalOnMissingBean
    public JwtDecoder jwtDecoder(@Value("${jwt.public-key-location}") Resource publicKeyLocation) throws IOException {
        RSAPublicKey publicKey;
        try (InputStream in = publicKeyLocation.getInputStream()) {
            publicKey = RsaKeyConverters.x509().convert(in);
        }
        return NimbusJwtDecoder.withPublicKey(publicKey).build();
    }
}
