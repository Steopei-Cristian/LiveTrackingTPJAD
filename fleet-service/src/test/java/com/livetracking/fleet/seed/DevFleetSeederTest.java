package com.livetracking.fleet.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@Testcontainers
@Import(TestJwtConfig.class)
class DevFleetSeederTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private DevFleetSeeder seeder;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Test
    void seedsVehiclesAndDriversIdempotently() throws Exception {
        assertThat(vehicleRepository.count()).isEqualTo(5);
        assertThat(driverRepository.count()).isEqualTo(3);

        Vehicle firstVehicle = vehicleRepository
                .findById(UUID.fromString("00000000-0000-0000-0000-000000000101"))
                .orElseThrow();
        assertThat(firstVehicle.getPlate()).isEqualTo("CJ-01-TRK");

        Driver firstDriver = driverRepository
                .findById(UUID.fromString("00000000-0000-0000-0000-000000000021"))
                .orElseThrow();
        assertThat(firstDriver.getUserId()).isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000011"));

        seeder.run(new DefaultApplicationArguments());

        assertThat(vehicleRepository.count()).isEqualTo(5);
        assertThat(driverRepository.count()).isEqualTo(3);
    }
}
