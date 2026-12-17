package com.livetracking.contracts.event;

import java.util.UUID;

/**
 * Published by fleet-service under {@link Events#VEHICLE_CREATED}; the GPS simulator places the new truck at its
 * depot.
 *
 * @param vehicleId the new truck's id
 * @param depotLat  latitude of the truck's depot, in degrees
 * @param depotLon  longitude of the truck's depot, in degrees
 */
public record VehicleCreatedEvent(UUID vehicleId, double depotLat, double depotLon) {}
