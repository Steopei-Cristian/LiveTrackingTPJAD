package com.livetracking.fleet.summary;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FleetSummaryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class FleetSummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FleetSummaryService fleetSummaryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void dispatcherGetsTheSummary() throws Exception {
        when(fleetSummaryService.summary()).thenReturn(new FleetSummaryResponse(3, 2, 4, 1, 5, 6, 7));

        mockMvc.perform(get("/api/fleet/summary")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehiclesTotal").value(3))
                .andExpect(jsonPath("$.vehiclesFree").value(2))
                .andExpect(jsonPath("$.driversTotal").value(4))
                .andExpect(jsonPath("$.driversFree").value(1))
                .andExpect(jsonPath("$.ridesPlanned").value(5))
                .andExpect(jsonPath("$.ridesInProgress").value(6))
                .andExpect(jsonPath("$.ridesCompleted").value(7));
    }

    @Test
    void driverIsForbidden() throws Exception {
        mockMvc.perform(get("/api/fleet/summary")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(fleetSummaryService);
    }
}
