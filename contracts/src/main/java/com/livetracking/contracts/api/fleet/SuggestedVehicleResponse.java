package com.livetracking.contracts.api.fleet;

import java.util.UUID;

/** distanceM is null when the truck has no known position. */
public record SuggestedVehicleResponse(UUID vehicleId, String plate, String model, Double distanceM) {}
