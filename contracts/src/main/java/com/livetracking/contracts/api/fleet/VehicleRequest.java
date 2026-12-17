package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

/**
 * Body sent by a dispatcher to fleet-service to create or edit a truck.
 *
 * @param plate    the licence plate; non-blank
 * @param model    the truck model; non-blank
 * @param depotLat latitude of the depot where the truck starts, between -90 and 90
 * @param depotLon longitude of the depot where the truck starts, between -180 and 180
 */
public record VehicleRequest(
        @NotBlank String plate,
        @NotBlank String model,
        @DecimalMin("-90") @DecimalMax("90") double depotLat,
        @DecimalMin("-180") @DecimalMax("180") double depotLon) {}
