package com.livetracking.contracts.internal;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/**
 * Question fleet-service asks tracking-service on {@link InternalPaths#RIDES_DRIVEN_DISTANCE} when it computes
 * statistics: how far did these rides actually drive?
 *
 * @param rideIds the rides to measure; the list must not be null (it may be empty)
 */
public record DrivenDistanceRequest(@NotNull List<UUID> rideIds) {}
