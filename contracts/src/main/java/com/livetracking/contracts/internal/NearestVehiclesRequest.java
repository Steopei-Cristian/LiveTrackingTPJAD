package com.livetracking.contracts.internal;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record NearestVehiclesRequest(double lat, double lon, @NotNull List<UUID> vehicleIds) {}
