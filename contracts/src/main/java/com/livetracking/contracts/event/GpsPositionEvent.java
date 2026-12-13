package com.livetracking.contracts.event;

import java.time.Instant;
import java.util.UUID;

/** rideId and driverUserId are null while the truck is idle. heading is degrees clockwise from north. */
public record GpsPositionEvent(
        UUID vehicleId,
        UUID rideId,
        UUID driverUserId,
        double lat,
        double lon,
        double heading,
        double speedKmh,
        Instant recordedAt) {}
