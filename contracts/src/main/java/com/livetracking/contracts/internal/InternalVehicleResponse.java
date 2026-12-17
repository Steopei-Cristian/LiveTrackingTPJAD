package com.livetracking.contracts.internal;

import java.util.UUID;

/**
 * A truck and its depot, returned by fleet-service on {@link InternalPaths#VEHICLES}. The GPS simulator reads it
 * at startup to place every truck at its depot.
 *
 * @param vehicleId the truck's id
 * @param depotLat  latitude of the truck's depot, in degrees (-90 to 90)
 * @param depotLon  longitude of the truck's depot, in degrees (-180 to 180)
 */
public record InternalVehicleResponse(UUID vehicleId, double depotLat, double depotLon) {}
