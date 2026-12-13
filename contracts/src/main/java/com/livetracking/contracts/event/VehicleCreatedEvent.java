package com.livetracking.contracts.event;

import java.util.UUID;

public record VehicleCreatedEvent(UUID vehicleId, double depotLat, double depotLon) {}
