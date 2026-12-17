package com.livetracking.contracts.api.tracking;

import java.util.List;
import java.util.UUID;

/**
 * The driven path of a ride, oldest point first. Returned by tracking-service to the frontend's history view.
 *
 * @param rideId the ride the track belongs to
 * @param points the recorded GPS points, oldest first
 */
public record RideTrackResponse(UUID rideId, List<TrackPoint> points) {}
