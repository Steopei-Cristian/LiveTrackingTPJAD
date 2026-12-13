package com.livetracking.contracts.api.fleet;

import com.livetracking.contracts.common.Place;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record RideRequest(@NotNull @Valid Place origin, @NotNull @Valid Place destination) {}
