package com.livetracking.fleet.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.auth.JwtClaims;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(SecurityConfigTest.PingController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, SecurityConfigTest.PingController.class})
class SecurityConfigTest {

    @RestController
    static class PingController {
        @GetMapping("/api/vehicles/ping")
        String vehiclesPing() {
            return "ok";
        }

        @GetMapping("/internal/ping")
        String internalPing() {
            return "ok";
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsARequestWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/vehicles/ping"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void rejectsADriverOnDispatcherEndpoints() throws Exception {
        mockMvc.perform(get("/api/vehicles/ping")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void acceptsADispatcher() throws Exception {
        mockMvc.perform(get("/api/vehicles/ping")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isOk());
    }

    @Test
    void leavesInternalEndpointsOpen() throws Exception {
        mockMvc.perform(get("/internal/ping")).andExpect(status().isOk());
    }

    @Test
    void convertsRoleClaimIntoRoleAuthorityAndKeepsSubjectAsName() {
        String sub = UUID.randomUUID().toString();
        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "RS256"),
                Map.of("sub", sub, JwtClaims.ROLE, "DISPATCHER"));

        AbstractAuthenticationToken auth = jwtAuthenticationConverter.convert(jwt);

        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo(sub);
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_DISPATCHER");
    }
}
