package com.livetracking.contracts.api.tracking;

import java.util.List;
import java.util.UUID;

/** The driven path of a ride, oldest point first. */
public record RideTrackResponse(UUID rideId, List<TrackPoint> points) {}
