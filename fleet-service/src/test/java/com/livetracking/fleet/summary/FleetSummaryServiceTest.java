package com.livetracking.fleet.summary;

import static org.assertj.core.api.Assertions.assertThat;

import com.livetracking.contracts.api.fleet.FleetSummaryResponse;
import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.TestJwtConfig;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "seed.enabled=false")
@Testcontainers
@Import(TestJwtConfig.class)
class FleetSummaryServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private FleetSummaryService service;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private RideRepository rideRepository;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        driverRepository.deleteAll();
        vehicleRepository.deleteAll();
    }

    @Test
    void countsAnEmptyFleetAsZeros() {
        assertThat(service.summary()).isEqualTo(new FleetSummaryResponse(0, 0, 0, 0, 0, 0, 0));
    }

    @Test
    void countsTrucksDriversAndRidesByStatus() {
        Vehicle vehicleA = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-01-TRK", "Volvo FH16", 46.77, 23.62));
        Vehicle vehicleB = vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-02-TRK", "MAN TGX", 46.75, 23.57));
        vehicleRepository.save(new Vehicle(UUID.randomUUID(), "CJ-03-TRK", "DAF XF", 46.76, 23.58));
        Driver driverX = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Ion", "111", "L1"));
        Driver driverY = driverRepository.save(new Driver(UUID.randomUUID(), UUID.randomUUID(), "Ana", "222", "L2"));

        Ride planned = newRide();
        planned.assign(vehicleB.getId(), driverY.getId());
        rideRepository.save(planned);
        rideRepository.save(newRide());

        Ride inProgress = newRide();
        inProgress.assign(vehicleA.getId(), driverX.getId());
        inProgress.start(Instant.now());
        rideRepository.save(inProgress);

        Ride completed = newRide();
        completed.assign(vehicleB.getId(), driverY.getId());
        completed.start(Instant.now());
        completed.complete(Instant.now());
        rideRepository.save(completed);

        assertThat(service.summary()).isEqualTo(new FleetSummaryResponse(3, 2, 2, 1, 2, 1, 1));
    }

    private static Ride newRide() {
        return new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "A"),
                new Place(46.78, 23.64, "B"),
                List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)),
                1000.0,
                120.0,
                Instant.now());
    }
}
