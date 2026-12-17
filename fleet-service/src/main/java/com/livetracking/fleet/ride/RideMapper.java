package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.RideResponse;

/** Converts {@link Ride} entities to their API representation. Static utility, not instantiable. */
public final class RideMapper {

    /** Prevents instantiation. */
    private RideMapper() {}

    /**
     * Maps a ride to the response sent to clients.
     *
     * @param ride the entity to convert; must not be null
     * @return a response with the ride's places, route, metrics, status, assignment and timestamps
     */
    public static RideResponse toResponse(Ride ride) {
        return new RideResponse(
                ride.getId(),
                ride.getOrigin(),
                ride.getDestination(),
                ride.getRoute(),
                ride.getDistanceM(),
                ride.getDurationS(),
                ride.getStatus(),
                ride.getVehicleId(),
                ride.getDriverId(),
                ride.getCreatedAt(),
                ride.getStartedAt(),
                ride.getCompletedAt());
    }
}
