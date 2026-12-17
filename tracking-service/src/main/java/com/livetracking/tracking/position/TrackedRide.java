package com.livetracking.tracking.position;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of {@code tracked_rides}: the tracking-side record of a ride, created when the ride starts and closed
 * when it completes.
 *
 * @param rideId      identifier of the ride, as assigned by fleet-service; never {@code null}
 * @param vehicleId   vehicle driving the ride; never {@code null}
 * @param driverId    user id of the driver; used to restrict track access to the owning driver; never {@code null}
 * @param startedAt   instant at which tracking-service received the ride-started event; never {@code null}
 * @param completedAt instant at which the ride-completed event was received, or {@code null} while the ride is
 *                    still in progress
 */
public record TrackedRide(UUID rideId, UUID vehicleId, UUID driverId, Instant startedAt, Instant completedAt) {}
