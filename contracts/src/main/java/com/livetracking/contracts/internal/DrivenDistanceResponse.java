package com.livetracking.contracts.internal;

import java.util.UUID;

/**
 * Length in metres of the path driven on a ride, measured from its GPS points. Returned by tracking-service
 * (one element per ride in a list) and read by fleet-service when it builds statistics.
 *
 * @param rideId the ride that was measured
 * @param drivenM the driven length in metres, summed over consecutive stored GPS points
 */
public record DrivenDistanceResponse(UUID rideId, double drivenM) {}
