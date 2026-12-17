package com.livetracking.contracts.api.tracking;

import java.time.Instant;

/**
 * One stored GPS point of a ride's track.
 *
 * @param lat        latitude in degrees
 * @param lon        longitude in degrees
 * @param recordedAt the moment the point was recorded
 */
public record TrackPoint(double lat, double lon, Instant recordedAt) {}
