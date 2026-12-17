package com.livetracking.contracts.api.fleet;

import java.util.UUID;

/**
 * A truck as returned by fleet-service to the frontend.
 *
 * @param id       the truck's id
 * @param plate    the licence plate
 * @param model    the truck model
 * @param depotLat latitude of the truck's depot, in degrees
 * @param depotLon longitude of the truck's depot, in degrees
 * @param free     true when the truck has no planned or in-progress ride
 */
public record VehicleResponse(UUID id, String plate, String model, double depotLat, double depotLon, boolean free) {}
