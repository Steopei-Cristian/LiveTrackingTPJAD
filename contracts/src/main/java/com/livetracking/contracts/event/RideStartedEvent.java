package com.livetracking.contracts.event;

import com.livetracking.contracts.common.LatLon;
import java.util.List;
import java.util.UUID;

/** driverUserId is the auth user id of the driver, not the fleet driver id. */
public record RideStartedEvent(
        UUID rideId,
        UUID vehicleId,
        UUID driverUserId,
        List<LatLon> route,
        double distanceM,
        double durationS) {}
