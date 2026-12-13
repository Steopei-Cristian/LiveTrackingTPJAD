package com.livetracking.fleet.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.fleet.TestJwtConfig;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
@Import(TestJwtConfig.class)
class InternalVehicleControllerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        vehicleRepository.deleteAll();
    }

    @Test
    void listsAllVehiclesWithExactFieldsWithoutAToken() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        vehicleRepository.saveAll(List.of(
                new Vehicle(id1, "CJ-01-TRK", "Volvo FH16", 46.77, 23.62),
                new Vehicle(id2, "CJ-02-TRK", "Scania R450", 46.78, 23.64)));

        String body = mockMvc.perform(get(InternalPaths.VEHICLES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Map<String, Object>> parsed = objectMapper.readValue(body, new TypeReference<>() {});
        assertThat(parsed).hasSize(2);
        assertThat(parsed)
                .allSatisfy(item -> assertThat(item.keySet())
                        .containsExactlyInAnyOrder("vehicleId", "depotLat", "depotLon"));
        assertThat(parsed)
                .extracting(item -> item.get("vehicleId"))
                .containsExactlyInAnyOrder(id1.toString(), id2.toString());
    }
}
