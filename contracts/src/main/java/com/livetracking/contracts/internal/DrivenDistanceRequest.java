package com.livetracking.contracts.internal;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record DrivenDistanceRequest(@NotNull List<UUID> rideIds) {}
