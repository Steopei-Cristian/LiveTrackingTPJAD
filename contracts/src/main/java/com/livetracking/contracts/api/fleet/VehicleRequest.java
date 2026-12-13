package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

public record VehicleRequest(
        @NotBlank String plate,
        @NotBlank String model,
        @DecimalMin("-90") @DecimalMax("90") double depotLat,
        @DecimalMin("-180") @DecimalMax("180") double depotLon) {}
