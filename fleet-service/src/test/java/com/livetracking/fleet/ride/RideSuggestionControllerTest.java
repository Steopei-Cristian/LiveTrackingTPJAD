package com.livetracking.fleet.ride;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.SuggestedVehicleResponse;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.common.UpstreamException;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(RideSuggestionController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RideSuggestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SuggestionService suggestionService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor dispatcherJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
    }

    @Test
    void dispatcherGetsTheSuggestions() throws Exception {
        UUID rideId = UUID.randomUUID();
        UUID near = UUID.randomUUID();
        UUID unknown = UUID.randomUUID();
        when(suggestionService.suggest(rideId)).thenReturn(List.of(
                new SuggestedVehicleResponse(near, "CJ-01-AAA", "Volvo FH", 1200.5),
                new SuggestedVehicleResponse(unknown, "CJ-02-BBB", "Scania R", null)));

        mockMvc.perform(get("/api/rides/{id}/suggested-vehicles", rideId).with(dispatcherJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehicleId").value(near.toString()))
                .andExpect(jsonPath("$[0].plate").value("CJ-01-AAA"))
                .andExpect(jsonPath("$[0].model").value("Volvo FH"))
                .andExpect(jsonPath("$[0].distanceM").value(1200.5))
                .andExpect(jsonPath("$[1].vehicleId").value(unknown.toString()))
                .andExpect(jsonPath("$[1].distanceM").isEmpty());
    }

    @Test
    void unreachableTrackingIsA502() throws Exception {
        UUID rideId = UUID.randomUUID();
        when(suggestionService.suggest(rideId))
                .thenThrow(new UpstreamException("The tracking service could not be reached."));

        mockMvc.perform(get("/api/rides/{id}/suggested-vehicles", rideId).with(dispatcherJwt()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("The tracking service could not be reached."));
    }

    @Test
    void unknownRideIsA404() throws Exception {
        UUID rideId = UUID.randomUUID();
        when(suggestionService.suggest(rideId)).thenThrow(new NotFoundException("Ride not found."));

        mockMvc.perform(get("/api/rides/{id}/suggested-vehicles", rideId).with(dispatcherJwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ride not found."));
    }

    @Test
    void driverIsForbidden() throws Exception {
        mockMvc.perform(get("/api/rides/{id}/suggested-vehicles", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isForbidden());
    }
}
