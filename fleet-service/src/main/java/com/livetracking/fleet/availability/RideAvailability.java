package com.livetracking.fleet.availability;

import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * {@link Availability} derived from rides: a vehicle or driver is busy while one of its rides is
 * {@code IN_PROGRESS}.
 *
 * <p>Reads the {@code rides} table of {@code fleet_db} on every call; nothing is cached.
 */
@Component
public class RideAvailability implements Availability {

    /** Source of the rides that are in progress. */
    private final RideRepository rideRepository;

    /**
     * Creates the availability view over the ride table.
     *
     * @param rideRepository repository queried for in-progress rides; must not be null
     */
    public RideAvailability(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Only {@code IN_PROGRESS} rides count; planned rides do not reserve a vehicle.
     */
    @Override
    public Set<UUID> busyVehicleIds() {
        return rideRepository.findByStatus(RideStatus.IN_PROGRESS).stream()
                .map(Ride::getVehicleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * {@inheritDoc}
     *
     * <p>Only {@code IN_PROGRESS} rides count; planned rides do not reserve a driver.
     */
    @Override
    public Set<UUID> busyDriverIds() {
        return rideRepository.findByStatus(RideStatus.IN_PROGRESS).stream()
                .map(Ride::getDriverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
