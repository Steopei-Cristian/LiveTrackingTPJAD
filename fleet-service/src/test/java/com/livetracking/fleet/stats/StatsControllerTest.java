package com.livetracking.fleet.stats;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.StatsResponse;
import com.livetracking.fleet.common.BadRequestException;
import com.livetracking.fleet.config.GlobalExceptionHandler;
import com.livetracking.fleet.config.SecurityConfig;
import java.time.LocalDate;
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

@WebMvcTest(StatsController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StatsControllerTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 10);
    private static final LocalDate TO = LocalDate.of(2026, 12, 16);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatsService statsService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static StatsResponse sample() {
        return new StatsResponse(
                FROM,
                TO,
                new StatsResponse.RideCounts(12, 1, 2),
                new StatsResponse.DistanceTotals(412.6, 34.4),
                true,
                List.of(new StatsResponse.DayStats(FROM, 0, 0.0)),
                List.of(),
                List.of());
    }

    @Test
    void dispatcherGetsFleetStatsWithTheParsedParameters() throws Exception {
        UUID driverId = UUID.randomUUID();
        when(statsService.fleetStats(FROM, TO, driverId)).thenReturn(sample());

        mockMvc.perform(get("/api/stats")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-16")
                        .param("driverId", driverId.toString())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-12-10"))
                .andExpect(jsonPath("$.to").value("2026-12-16"))
                .andExpect(jsonPath("$.rides.completed").value(12))
                .andExpect(jsonPath("$.distance.totalKm").value(412.6))
                .andExpect(jsonPath("$.distanceMeasured").value(true))
                .andExpect(jsonPath("$.perDay[0].date").value("2026-12-10"));

        verify(statsService).fleetStats(FROM, TO, driverId);
    }

    @Test
    void dispatcherMayOmitEveryParameter() throws Exception {
        when(statsService.fleetStats(null, null, null)).thenReturn(sample());

        mockMvc.perform(get("/api/stats")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isOk());

        verify(statsService).fleetStats(null, null, null);
    }

    @Test
    void driverCannotReadFleetStats() throws Exception {
        mockMvc.perform(get("/api/stats")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(statsService);
    }

    @Test
    void dispatcherCannotReadDriverStats() throws Exception {
        mockMvc.perform(get("/api/stats/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(statsService);
    }

    @Test
    void driverGetsOwnStatsResolvedFromTheTokenSubject() throws Exception {
        UUID userId = UUID.randomUUID();
        when(statsService.driverStats(userId, FROM, TO)).thenReturn(sample());

        mockMvc.perform(get("/api/stats/me")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-16")
                        .with(jwt().jwt(j -> j.subject(userId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rides.completed").value(12));

        verify(statsService).driverStats(userId, FROM, TO);
    }

    @Test
    void withoutATokenTheResponseIs401() throws Exception {
        mockMvc.perform(get("/api/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/stats/me")).andExpect(status().isUnauthorized());

        verifyNoInteractions(statsService);
    }

    @Test
    void malformedDateIs400() throws Exception {
        mockMvc.perform(get("/api/stats")
                        .param("from", "2026-13-01")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(statsService);
    }

    @Test
    void badRequestFromTheServiceKeepsItsMessage() throws Exception {
        when(statsService.fleetStats(any(), any(), any()))
                .thenThrow(new BadRequestException("The start date must be on or before the end date."));

        mockMvc.perform(get("/api/stats")
                        .param("from", "2026-12-16")
                        .param("to", "2026-12-10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The start date must be on or before the end date."));
    }
}
