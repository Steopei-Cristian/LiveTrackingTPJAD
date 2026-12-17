package com.livetracking.contracts.api.fleet;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.common.Place;
import com.livetracking.contracts.common.RideStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A ride as returned by fleet-service to the frontend. vehicleId, driverId, startedAt and completedAt are null
 * until they apply. driverId is the fleet driver id.
 *
 * @param id          the ride id
 * @param origin      where the ride starts
 * @param destination where the ride ends
 * @param route       the planned path from origin to destination
 * @param distanceM   planned route length in metres
 * @param durationS   planned route duration in seconds
 * @param status      the ride's lifecycle state
 * @param vehicleId   the assigned truck, or null
 * @param driverId    the assigned fleet driver, or null
 * @param createdAt   when the ride was planned
 * @param startedAt   when the ride started, or null
 * @param completedAt when the ride finished, or null
 */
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
