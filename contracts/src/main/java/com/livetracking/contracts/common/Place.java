package com.livetracking.contracts.common;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

/**
 * A named point: a ride's origin or destination. Used in requests (validated) and in responses.
 *
 * @param lat   latitude in degrees; must be between -90 and 90
 * @param lon   longitude in degrees; must be between -180 and 180
 * @param label the address or name shown to users; must be non-blank
 */
public record Place(
        @DecimalMin("-90") @DecimalMax("90") double lat,
        @DecimalMin("-180") @DecimalMax("180") double lon,
        @NotBlank String label) {}
