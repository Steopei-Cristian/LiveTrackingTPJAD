package com.livetracking.contracts.api.tracking;

import java.time.Instant;

public record TrackPoint(double lat, double lon, Instant recordedAt) {}
