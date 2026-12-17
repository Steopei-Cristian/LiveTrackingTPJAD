package com.livetracking.contracts.event;

import java.util.UUID;

/**
 * Published under {@link Events#RIDE_COMPLETED} when a truck reaches the destination of its ride. Consumed by
 * fleet-service (marks the ride completed) and tracking-service.
 *
 * @param rideId the ride that finished
 */
public record RideCompletedEvent(UUID rideId) {}
