package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Body sent by a dispatcher to fleet-service to assign a truck and a driver to a ride.
 *
 * @param vehicleId the truck to assign; must not be null
 * @param driverId  the fleet driver id (not the auth user id) to assign; must not be null
 */
public record AssignmentRequest(@NotNull UUID vehicleId, @NotNull UUID driverId) {}
