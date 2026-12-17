package com.livetracking.contracts.api.fleet;

import com.livetracking.contracts.common.Place;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Body sent by a dispatcher to fleet-service to plan a ride. fleet-service asks Mapbox for the route (needs
 * MAPBOX_TOKEN).
 *
 * @param origin      where the ride starts; must not be null, and is itself validated
 * @param destination where the ride ends; must not be null, and is itself validated
 */
public record RideRequest(@NotNull @Valid Place origin, @NotNull @Valid Place destination) {}
