package com.livetracking.fleet.seed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "seed.enabled", havingValue = "true", matchIfMissing = true)
public class DevFleetSeeder implements ApplicationRunner {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final ObjectMapper objectMapper;

    public DevFleetSeeder(
            VehicleRepository vehicleRepository, DriverRepository driverRepository, ObjectMapper objectMapper) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (vehicleRepository.count() == 0) {
            List<SeedVehicle> seedVehicles = readSeed("seed/vehicles.json", new TypeReference<>() {});
            vehicleRepository.saveAll(seedVehicles.stream()
                    .map(v -> new Vehicle(v.id(), v.plate(), v.model(), v.depotLat(), v.depotLon()))
                    .toList());
        }
        if (driverRepository.count() == 0) {
            List<SeedDriver> seedDrivers = readSeed("seed/drivers.json", new TypeReference<>() {});
            driverRepository.saveAll(seedDrivers.stream()
                    .map(d -> new Driver(d.id(), d.userId(), d.name(), d.phone(), d.licenceNo()))
                    .toList());
        }
    }

    private <T> T readSeed(String path, TypeReference<T> type) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, type);
        }
    }

    private record SeedVehicle(UUID id, String plate, String model, double depotLat, double depotLon) {}

    private record SeedDriver(UUID id, UUID userId, String name, String phone, String licenceNo) {}
}
