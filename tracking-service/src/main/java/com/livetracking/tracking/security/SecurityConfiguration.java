package com.livetracking.tracking.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.common.ErrorResponse;
import java.io.IOException;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * HTTP security of tracking-service: it is an OAuth2 resource server that validates the RS256 JWT issued by
 * auth-service with the public key from {@code jwt.public-key-location}. Only the ride-track endpoint needs a
 * token (DISPATCHER or DRIVER); {@code /internal/**} (service-to-service, not routed by the gateway), the health
 * check and the {@code /ws} handshake are open, because the WebSocket is authenticated separately on the STOMP
 * CONNECT frame (see {@link StompSecurityConfiguration}).
 */
@Configuration
public class SecurityConfiguration {

    /**
     * Creates the configuration; Spring instantiates it once at startup.
     */
    public SecurityConfiguration() {
    }

    /**
     * Builds the decoder that verifies JWT signatures.
     *
     * @param publicKeyLocation location of the PEM (X.509) RSA public key, from {@code jwt.public-key-location};
     *                          must be readable
     * @return a decoder that accepts tokens signed by the matching private key
     * @throws IOException if the key resource cannot be opened or read
     */
    @Bean
    JwtDecoder jwtDecoder(@Value("${jwt.public-key-location}") Resource publicKeyLocation) throws IOException {
        try (var input = publicKeyLocation.getInputStream()) {
            RSAPublicKey publicKey = org.springframework.security.converter.RsaKeyConverters.x509().convert(input);
            return NimbusJwtDecoder.withPublicKey(publicKey).build();
        }
    }

    /**
     * Builds the converter that turns a validated JWT into an authentication whose authority is the token's
     * {@code role} claim prefixed with {@code ROLE_}.
     *
     * @return the converter; a token without a role claim yields no authorities
     */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            if (role == null || role.isBlank()) return List.of();
            return List.of(new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }

    /**
     * Defines the request rules: stateless JWT resource server, JSON error bodies and the route table described in
     * the class comment.
     *
     * @param http      Spring Security builder; not {@code null}
     * @param converter converts validated JWTs into authentications; not {@code null}
     * @param mapper    Jackson mapper used to write error bodies; not {@code null}
     * @return the filter chain applied to every HTTP request
     * @throws Exception if Spring Security fails to build the chain
     */
    @Bean
    SecurityFilterChain trackingSecurity(HttpSecurity http, JwtAuthenticationConverter converter,
            ObjectMapper mapper) throws Exception {
        var entryPoint = jsonEntryPoint(mapper, HttpStatus.UNAUTHORIZED, "Authentication is required.");
        var deniedHandler = jsonAccessDeniedHandler(mapper);
        return http
                .csrf(csrf -> csrf.disable())
                // CORS is answered once, by the gateway; adding it here too duplicates the header.
                .cors(cors -> cors.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/ws", "/ws/**", "/internal/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tracking/rides/*/track").hasAnyRole("DISPATCHER", "DRIVER")
                        // Any other /api path is closed (deny-by-default); only the matcher above opens one.
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().permitAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    /**
     * Creates the handler for requests that lack valid credentials.
     *
     * @param mapper  Jackson mapper used to write the body; not {@code null}
     * @param status  HTTP status to send; not {@code null}
     * @param message text placed in the error body; not {@code null}
     * @return an entry point that writes the JSON error
     */
    private AuthenticationEntryPoint jsonEntryPoint(ObjectMapper mapper, HttpStatus status, String message) {
        return (request, response, exception) -> writeError(mapper, response, status, message);
    }

    /**
     * Creates the handler for authenticated callers whose role is not allowed.
     *
     * @param mapper Jackson mapper used to write the body; not {@code null}
     * @return a handler that writes a 403 JSON error
     */
    private AccessDeniedHandler jsonAccessDeniedHandler(ObjectMapper mapper) {
        return (request, response, exception) -> writeError(mapper, response, HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource.");
    }

    /**
     * Writes the shared {@link ErrorResponse} JSON to the servlet response.
     *
     * @param mapper   Jackson mapper used to serialise the body; not {@code null}
     * @param response servlet response to write to; not {@code null}
     * @param status   HTTP status to set; not {@code null}
     * @param message  text placed in the error body; not {@code null}
     * @throws IOException if writing to the response stream fails
     */
    private void writeError(ObjectMapper mapper, jakarta.servlet.http.HttpServletResponse response,
            HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), new ErrorResponse(status.value(), message));
    }
}
