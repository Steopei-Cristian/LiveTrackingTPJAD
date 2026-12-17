package com.livetracking.fleet.availability;

import java.util.Set;
import java.util.UUID;

/**
 * Tells which vehicles and drivers are currently occupied.
 *
 * <p>The vehicle, driver, ride and summary services use it to flag busy resources, to refuse deleting them or
 * starting a second ride on them, and to leave busy trucks out of ride suggestions. The only implementation is
 * {@link RideAvailability}.
 */
public interface Availability {

    /**
     * Lists the vehicles that cannot take a new ride right now.
     *
     * @return ids of vehicles assigned to a ride in progress; never null, possibly empty
     */
    Set<UUID> busyVehicleIds();

    /**
     * Lists the drivers that cannot take a new ride right now.
     *
     * @return ids of drivers assigned to a ride in progress; never null, possibly empty
     */
    Set<UUID> busyDriverIds();
}
