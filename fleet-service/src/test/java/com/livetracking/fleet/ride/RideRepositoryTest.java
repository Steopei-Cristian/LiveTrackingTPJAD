package com.livetracking.fleet.ride;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class RideRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private EntityManager entityManager;

    private static Ride newRide(List<LatLon> route) {
        return new Ride(
                UUID.randomUUID(),
                new Place(46.77, 23.62, "Depot"),
                new Place(46.79, 23.65, "Warehouse"),
                route,
                3200.0,
                420.0,
                Instant.parse("2026-12-13T10:00:00Z"));
    }

    @Test
    void storesAndReadsTheRoute() {
        List<LatLon> points = List.of(
                new LatLon(46.77, 23.62), new LatLon(46.78, 23.635), new LatLon(46.79, 23.65));
        Ride ride = newRide(points);

        rideRepository.saveAndFlush(ride);
        entityManager.clear();

        Ride loaded = rideRepository.findById(ride.getId()).orElseThrow();
        assertThat(loaded.getRoute()).containsExactlyElementsOf(points);
    }

    @Test
    void refusesTwoInProgressRidesForOneVehicle() {
        Vehicle vehicle = vehicleRepository.saveAndFlush(new Vehicle(UUID.randomUUID(), "CJ-10-TRK", "Volvo", 46.77, 23.62));
        Driver d1 = driverRepository.saveAndFlush(new Driver(UUID.randomUUID(), UUID.randomUUID(), "D1", "111", "L1"));
        Driver d2 = driverRepository.saveAndFlush(new Driver(UUID.randomUUID(), UUID.randomUUID(), "D2", "222", "L2"));

        Ride first = newRide(List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)));
        first.assign(vehicle.getId(), d1.getId());
        first.start(Instant.parse("2026-12-13T10:05:00Z"));
        rideRepository.saveAndFlush(first);

        Ride second = newRide(List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)));
        second.assign(vehicle.getId(), d2.getId());
        second.start(Instant.parse("2026-12-13T10:06:00Z"));

        assertThatThrownBy(() -> rideRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesTwoInProgressRidesForOneDriver() {
        Vehicle v1 = vehicleRepository.saveAndFlush(new Vehicle(UUID.randomUUID(), "CJ-11-TRK", "Volvo", 46.77, 23.62));
        Vehicle v2 = vehicleRepository.saveAndFlush(new Vehicle(UUID.randomUUID(), "CJ-12-TRK", "Scania", 46.77, 23.62));
        Driver driver = driverRepository.saveAndFlush(new Driver(UUID.randomUUID(), UUID.randomUUID(), "D1", "111", "L1"));

        Ride first = newRide(List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)));
        first.assign(v1.getId(), driver.getId());
        first.start(Instant.parse("2026-12-13T10:05:00Z"));
        rideRepository.saveAndFlush(first);

        Ride second = newRide(List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)));
        second.assign(v2.getId(), driver.getId());
        second.start(Instant.parse("2026-12-13T10:06:00Z"));

        assertThatThrownBy(() -> rideRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingAVehicleClearsItFromItsRides() {
        Vehicle vehicle = vehicleRepository.saveAndFlush(new Vehicle(UUID.randomUUID(), "CJ-13-TRK", "MAN", 46.77, 23.62));
        Driver driver = driverRepository.saveAndFlush(new Driver(UUID.randomUUID(), UUID.randomUUID(), "D1", "111", "L1"));

        Ride ride = newRide(List.of(new LatLon(46.77, 23.62), new LatLon(46.78, 23.64)));
        ride.assign(vehicle.getId(), driver.getId());
        rideRepository.saveAndFlush(ride);

        vehicleRepository.delete(vehicle);
        vehicleRepository.flush();
        entityManager.clear();

        Ride reloaded = rideRepository.findById(ride.getId()).orElseThrow();
        assertThat(reloaded.getVehicleId()).isNull();
        assertThat(reloaded.getDriverId()).isEqualTo(driver.getId());
    }
}
