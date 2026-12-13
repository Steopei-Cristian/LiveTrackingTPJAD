package com.livetracking.contracts.internal;

import java.util.UUID;

public record InternalVehicleResponse(UUID vehicleId, double depotLat, double depotLon) {}
