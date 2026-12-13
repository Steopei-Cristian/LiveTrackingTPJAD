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
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfiguration {
    @Bean
    JwtDecoder jwtDecoder(@Value("${jwt.public-key-location}") Resource publicKeyLocation) throws IOException {
        try (var input = publicKeyLocation.getInputStream()) {
            RSAPublicKey publicKey = org.springframework.security.converter.RsaKeyConverters.x509().convert(input);
            return NimbusJwtDecoder.withPublicKey(publicKey).build();
        }
    }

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

    @Bean
    SecurityFilterChain trackingSecurity(HttpSecurity http, JwtAuthenticationConverter converter,
            ObjectMapper mapper) throws Exception {
        var entryPoint = jsonEntryPoint(mapper, HttpStatus.UNAUTHORIZED, "Authentication is required.");
        var deniedHandler = jsonAccessDeniedHandler(mapper);
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/ws", "/ws/**", "/internal/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tracking/rides/*/track").hasAnyRole("DISPATCHER", "DRIVER")
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().permitAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    private AuthenticationEntryPoint jsonEntryPoint(ObjectMapper mapper, HttpStatus status, String message) {
        return (request, response, exception) -> writeError(mapper, response, status, message);
    }

    private AccessDeniedHandler jsonAccessDeniedHandler(ObjectMapper mapper) {
        return (request, response, exception) -> writeError(mapper, response, HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource.");
    }

    private void writeError(ObjectMapper mapper, jakarta.servlet.http.HttpServletResponse response,
            HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), new ErrorResponse(status.value(), message));
    }
}
