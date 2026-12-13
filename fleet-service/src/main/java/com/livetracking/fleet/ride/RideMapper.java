package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.RideResponse;

public final class RideMapper {

    private RideMapper() {}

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
