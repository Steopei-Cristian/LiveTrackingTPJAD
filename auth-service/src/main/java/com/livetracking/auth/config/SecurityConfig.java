package com.livetracking.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP security of auth-service. The service issues tokens but does not check them: it is stateless and exposes only
 * the login, the internal user endpoints and the health check, and denies everything else. The internal endpoints are
 * open at this level because the gateway never routes {@code /internal/**}, so only services on the Docker network can
 * reach them.
 */
@Configuration
public class SecurityConfig {

    /** Creates the configuration class; Spring instantiates it, it holds no state. */
    public SecurityConfig() {}

    /**
     * Builds the filter chain: CSRF and sessions are off, {@code /api/auth/login}, {@code /internal/**} and
     * {@code /actuator/health} are permitted, any other request is denied.
     *
     * @param http the servlet security builder provided by Spring
     * @return the configured filter chain
     * @throws Exception if the chain cannot be built (declared by {@link HttpSecurity#build()})
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/api/auth/login", "/internal/**", "/actuator/health")
                        .permitAll()
                        .anyRequest()
                        .denyAll())
                .build();
    }

    /**
     * Provides the BCrypt encoder that hashes new passwords and checks login attempts.
     *
     * @return the password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
