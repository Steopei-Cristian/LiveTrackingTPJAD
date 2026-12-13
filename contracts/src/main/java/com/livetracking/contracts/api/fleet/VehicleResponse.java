package com.livetracking.contracts.api.fleet;

import java.util.UUID;

public record VehicleResponse(UUID id, String plate, String model, double depotLat, double depotLon, boolean free) {}
