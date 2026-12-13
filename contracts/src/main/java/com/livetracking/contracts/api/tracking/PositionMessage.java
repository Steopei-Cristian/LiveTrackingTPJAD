package com.livetracking.contracts.api.tracking;

import java.time.Instant;
import java.util.UUID;

/** The live message pushed to browsers. rideId is null while the truck is idle. */
public record PositionMessage(
        UUID vehicleId,
        UUID rideId,
        double lat,
        double lon,
        double heading,
        double speedKmh,
        Instant recordedAt) {}
