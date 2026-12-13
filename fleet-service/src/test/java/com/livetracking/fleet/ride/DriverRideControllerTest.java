package com.livetracking.fleet.ride;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({DriverRideController.class, RideController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class DriverRideControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DriverRideService driverRideService;

    @MockitoBean
    private RideService rideService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RideResponse sampleRide(UUID id, RideStatus status) {
        return new RideResponse(
                id,
                new Place(46.77, 23.62, "Origin"),
                new Place(46.78, 23.64, "Dest"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                2100.0,
                300.0,
                status,
                UUID.randomUUID(),
                UUID.randomUUID(),
                Instant.parse("2026-12-13T10:00:00Z"),
                status == RideStatus.IN_PROGRESS ? Instant.parse("2026-12-13T10:10:00Z") : null,
                null);
    }

    @Test
    void dispatcherTokenOnStartReturns403() throws Exception {
        UUID rideId = UUID.randomUUID();
        mockMvc.perform(post("/api/rides/{id}/start", rideId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void driverTokenOnStartReturns200() throws Exception {
        UUID rideId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(driverRideService.start(rideId, userId)).thenReturn(sampleRide(rideId, RideStatus.IN_PROGRESS));

        mockMvc.perform(post("/api/rides/{id}/start", rideId)
                        .with(jwt().jwt(j -> j.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(rideId.toString()))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void currentRoutesToDriverControllerNotGetById() throws Exception {
        UUID rideId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(driverRideService.current(userId)).thenReturn(sampleRide(rideId, RideStatus.PLANNED));

        mockMvc.perform(get("/api/rides/current")
                        .with(jwt().jwt(j -> j.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(rideId.toString()));

        verify(driverRideService).current(userId);
        verifyNoInteractions(rideService);
    }
}
