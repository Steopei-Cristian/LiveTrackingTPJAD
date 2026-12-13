package com.livetracking.fleet.availability;

import java.util.Set;
import java.util.UUID;

public interface Availability {

    Set<UUID> busyVehicleIds();

    Set<UUID> busyDriverIds();
}
