package com.livetracking.contracts.internal;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * Question fleet-service asks tracking-service on {@link InternalPaths#VEHICLES_NEAREST} when it suggests a truck
 * for a ride: which of these free trucks is closest to the ride's origin?
 *
 * @param lat        latitude of the reference point, in degrees
 * @param lon        longitude of the reference point, in degrees
 * @param vehicleIds the candidate trucks to order; the list must not be null
 */
public record NearestVehiclesRequest(double lat, double lon, @NotNull List<UUID> vehicleIds) {}
