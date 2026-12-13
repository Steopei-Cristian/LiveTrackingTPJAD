package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignmentRequest(@NotNull UUID vehicleId, @NotNull UUID driverId) {}
