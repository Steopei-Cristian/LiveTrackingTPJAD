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

/**
 * Fills an empty {@code fleet_db} with the demo vehicles and drivers at start-up.
 *
 * <p>Reads {@code seed/vehicles.json} and {@code seed/drivers.json} from the classpath (shipped in the contracts
 * module, where auth-service's matching {@code users.json} lives too, so driver {@code userId}s line up with the
 * seeded logins). Each table is seeded only while it is empty, so restarts never duplicate data. Disabled by
 * setting {@code seed.enabled=false}; on by default.
 */
@Component
@ConditionalOnProperty(name = "seed.enabled", havingValue = "true", matchIfMissing = true)
public class DevFleetSeeder implements ApplicationRunner {

    /** Target of the seeded vehicles. */
    private final VehicleRepository vehicleRepository;

    /** Target of the seeded drivers. */
    private final DriverRepository driverRepository;

    /** Jackson mapper that parses the seed files. */
    private final ObjectMapper objectMapper;

    /**
     * Creates the seeder.
     *
     * @param vehicleRepository vehicle persistence; must not be null
     * @param driverRepository driver persistence; must not be null
     * @param objectMapper JSON parser for the seed files; must not be null
     */
    public DevFleetSeeder(
            VehicleRepository vehicleRepository, DriverRepository driverRepository, ObjectMapper objectMapper) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Inserts the seed vehicles and drivers into whichever of the two tables is empty.
     *
     * @param args application arguments; not used
     * @throws IOException when a seed file is missing from the classpath or is not valid JSON; start-up then fails
     */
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

    /**
     * Parses a JSON resource from the classpath.
     *
     * @param path classpath location, for example {@code seed/vehicles.json}
     * @param type Jackson type token describing the expected structure
     * @param <T> the parsed type
     * @return the parsed content
     * @throws IOException when the resource cannot be read or parsed
     */
    private <T> T readSeed(String path, TypeReference<T> type) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, type);
        }
    }

    /**
     * One vehicle entry of {@code seed/vehicles.json}.
     *
     * @param id fixed vehicle id
     * @param plate licence plate
     * @param model model name
     * @param depotLat depot latitude in degrees
     * @param depotLon depot longitude in degrees
     */
    private record SeedVehicle(UUID id, String plate, String model, double depotLat, double depotLon) {}

    /**
     * One driver entry of {@code seed/drivers.json}.
     *
     * @param id fixed driver id
     * @param userId id of the matching seeded auth-service user
     * @param name full name
     * @param phone phone number
     * @param licenceNo driving licence number
     */
    private record SeedDriver(UUID id, UUID userId, String name, String phone, String licenceNo) {}
}
