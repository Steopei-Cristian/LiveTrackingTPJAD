package com.livetracking.contracts.event;

import java.util.UUID;

/**
 * Published by fleet-service under {@link Events#VEHICLE_DELETED}; the GPS simulator and tracking-service
 * forget the truck.
 *
 * @param vehicleId the id of the deleted truck
 */
public record VehicleDeletedEvent(UUID vehicleId) {}
