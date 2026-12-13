package com.livetracking.contracts.internal;

import java.util.UUID;

/** distanceM is null when the truck has no known position; such trucks come last. */
public record NearestVehicleResponse(UUID vehicleId, Double distanceM) {}
