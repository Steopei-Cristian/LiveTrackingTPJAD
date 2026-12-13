package com.livetracking.contracts.api.fleet;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** vehicleId, driverId, startedAt and completedAt are null until they apply. driverId is the fleet driver id. */
public record RideResponse(
        UUID id,
        Place origin,
        Place destination,
        List<LatLon> route,
        double distanceM,
        double durationS,
        RideStatus status,
        UUID vehicleId,
        UUID driverId,
        Instant createdAt,
        Instant startedAt,
        Instant completedAt) {}
