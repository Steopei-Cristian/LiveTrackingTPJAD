package com.livetracking.fleet.ride;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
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

@WebMvcTest(RideController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RideControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RideService rideService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor dispatcherJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
    }

    @Test
    void createReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        RideResponse response = new RideResponse(
                id,
                new Place(46.77, 23.62, "Depot"),
                new Place(46.78, 23.64, "Warehouse"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                RideStatus.PLANNED,
                null,
                null,
                Instant.parse("2026-12-13T10:00:00Z"),
                null,
                null);
        when(rideService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/rides")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "origin":{"lat":46.77,"lon":23.62,"label":"Depot"},
                                  "destination":{"lat":46.78,"lon":23.64,"label":"Warehouse"}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("PLANNED"));
    }

    @Test
    void rejectsAMissingDestination() throws Exception {
        mockMvc.perform(post("/api/rides")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"origin":{"lat":46.77,"lon":23.62,"label":"Depot"}}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsLatitudeOutOfRange() throws Exception {
        mockMvc.perform(post("/api/rides")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "origin":{"lat":91,"lon":23.62,"label":"Depot"},
                                  "destination":{"lat":46.78,"lon":23.64,"label":"Warehouse"}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsInvalidStatusFilter() throws Exception {
        mockMvc.perform(get("/api/rides").param("status", "NOPE").with(dispatcherJwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void driverTokenOnListReturns403() throws Exception {
        mockMvc.perform(get("/api/rides")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
