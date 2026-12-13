package com.livetracking.tracking.position;

import java.time.Instant;
import java.util.UUID;

public record TrackedRide(UUID rideId, UUID vehicleId, UUID driverId, Instant startedAt, Instant completedAt) {}
