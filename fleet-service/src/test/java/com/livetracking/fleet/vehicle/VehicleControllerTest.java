package com.livetracking.fleet.vehicle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.api.fleet.VehicleResponse;
import com.livetracking.fleet.common.NotFoundException;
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

@WebMvcTest(VehicleController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class VehicleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VehicleService vehicleService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor dispatcherJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
    }

    @Test
    void createReturns201WithTheBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(vehicleService.create(any()))
                .thenReturn(new VehicleResponse(id, "CJ-01-TRK", "Volvo FH16", 46.77, 23.62, true));

        mockMvc.perform(post("/api/vehicles")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plate":"CJ-01-TRK","model":"Volvo FH16","depotLat":46.77,"depotLon":23.62}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.plate").value("CJ-01-TRK"))
                .andExpect(jsonPath("$.free").value(true));
    }

    @Test
    void rejectsALatitudeOutOfRange() throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plate":"CJ-01-TRK","model":"Volvo FH16","depotLat":123,"depotLon":23.62}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rejectsABlankPlate() throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plate":"   ","model":"Volvo FH16","depotLat":46.77,"depotLon":23.62}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unknownVehicleIs404WithMessage() throws Exception {
        UUID id = UUID.randomUUID();
        when(vehicleService.get(id)).thenThrow(new NotFoundException("Vehicle not found."));

        mockMvc.perform(get("/api/vehicles/" + id).with(dispatcherJwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Vehicle not found."));
    }

    @Test
    void deleteReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/vehicles/" + id).with(dispatcherJwt())).andExpect(status().isNoContent());

        verify(vehicleService).delete(id);
    }
}
