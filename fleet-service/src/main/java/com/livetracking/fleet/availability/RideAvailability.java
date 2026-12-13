package com.livetracking.fleet.availability;

import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class RideAvailability implements Availability {

    private final RideRepository rideRepository;

    public RideAvailability(RideRepository rideRepository) {
        this.rideRepository = rideRepository;
    }

    @Override
    public Set<UUID> busyVehicleIds() {
        return rideRepository.findByStatus(RideStatus.IN_PROGRESS).stream()
                .map(Ride::getVehicleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<UUID> busyDriverIds() {
        return rideRepository.findByStatus(RideStatus.IN_PROGRESS).stream()
                .map(Ride::getDriverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
