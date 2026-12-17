package com.livetracking.contracts.internal;

import java.util.UUID;

/**
 * One entry of tracking-service's reply to {@link NearestVehiclesRequest}, ordered nearest first.
 * distanceM is null when the truck has no known position; such trucks come last.
 *
 * @param vehicleId the truck's id
 * @param distanceM straight-line distance in metres from the requested point to the truck's last known position,
 *                  or null when no position is known
 */
public record NearestVehicleResponse(UUID vehicleId, Double distanceM) {}
