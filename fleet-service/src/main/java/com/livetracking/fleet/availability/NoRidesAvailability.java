package com.livetracking.fleet.availability;

import java.util.Set;
import java.util.UUID;

public class NoRidesAvailability implements Availability {

    @Override
    public Set<UUID> busyVehicleIds() {
        return Set.of();
    }

    @Override
    public Set<UUID> busyDriverIds() {
        return Set.of();
    }
}
