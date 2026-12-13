package com.livetracking.fleet.driver;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.DriverResponse;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(DriverController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class DriverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverService driverService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor dispatcherJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
    }

    @Test
    void createReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(driverService.create(any()))
                .thenReturn(new DriverResponse(id, userId, "Ion Pop", "+40 700 111 222", "CJ-C-123", true));

        mockMvc.perform(post("/api/drivers")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ion@livetracking.test","password":"secret123","name":"Ion Pop","phone":"+40 700 111 222","licenceNo":"CJ-C-123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.name").value("Ion Pop"))
                .andExpect(jsonPath("$.free").value(true));
    }

    @Test
    void rejectsA7CharacterPassword() throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ion@livetracking.test","password":"1234567","name":"Ion Pop","phone":"+40 700 111 222","licenceNo":"CJ-C-123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsAnInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"secret123","name":"Ion Pop","phone":"+40 700 111 222","licenceNo":"CJ-C-123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void driverTokenReturns403() throws Exception {
        mockMvc.perform(post("/api/drivers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ion@livetracking.test","password":"secret123","name":"Ion Pop","phone":"+40 700 111 222","licenceNo":"CJ-C-123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
