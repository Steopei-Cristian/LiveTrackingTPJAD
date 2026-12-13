package com.livetracking.fleet.ride;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
@Import(TestJwtConfig.class)
class RideAssignmentTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    private Vehicle v1;
    private Vehicle v2;
    private Driver d1;
    private Driver d2;
    private Ride ride;

    private static RequestPostProcessor dispatcherJwt() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
    }

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        vehicleRepository.deleteAll();
        driverRepository.deleteAll();

        v1 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-01-TRK", "Volvo", 46.77, 23.62));
        v2 = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "Scania", 46.78, 23.63));
        d1 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Andrei", "111", "L1"));
        d2 = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Maria", "222", "L2"));
        ride = rideRepository.save(new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Depot"),
                new Place(46.79, 23.65, "Warehouse"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.79, 23.65)),
                2500.0,
                320.0,
                Instant.parse("2026-12-13T10:00:00Z")));
    }

    @Test
    void assignsATruckAndADriver() throws Exception {
        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + v1.getId() + "\",\"driverId\":\"" + d1.getId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(v1.getId().toString()))
                .andExpect(jsonPath("$.driverId").value(d1.getId().toString()));
    }

    @Test
    void reassigningReplacesBoth() throws Exception {
        ride.assign(v1.getId(), d1.getId());
        rideRepository.save(ride);

        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + v2.getId() + "\",\"driverId\":\"" + d2.getId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(v2.getId().toString()))
                .andExpect(jsonPath("$.driverId").value(d2.getId().toString()));
    }

    @Test
    void unknownVehicleIs404() throws Exception {
        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + UUID.randomUUID() + "\",\"driverId\":\"" + d1.getId() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Vehicle not found."));
    }

    @Test
    void unknownDriverIs404() throws Exception {
        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + v1.getId() + "\",\"driverId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Driver not found."));
    }

    @Test
    void refusesToReassignARideInProgress() throws Exception {
        ride.assign(v1.getId(), d1.getId());
        ride.start(Instant.parse("2026-12-13T10:15:00Z"));
        rideRepository.save(ride);

        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + v2.getId() + "\",\"driverId\":\"" + d2.getId() + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Only a planned ride can be changed."));
    }

    @Test
    void rejectsAMissingDriverId() throws Exception {
        mockMvc.perform(put("/api/rides/{id}/assignment", ride.getId())
                        .with(dispatcherJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\":\"" + v1.getId() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
