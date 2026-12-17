package com.livetracking.contracts.api.fleet;

import java.util.UUID;

/**
 * A free truck proposed for a ride, nearest to the ride's origin first. Returned by fleet-service to the
 * dispatcher.
 *
 * @param vehicleId the truck's id
 * @param plate     the truck's licence plate
 * @param model     the truck's model
 * @param distanceM distance in metres from the ride's origin; null when the truck has no known position
 */
public record SuggestedVehicleResponse(UUID vehicleId, String plate, String model, Double distanceM) {}
