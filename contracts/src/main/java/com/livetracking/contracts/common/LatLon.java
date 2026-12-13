package com.livetracking.contracts.common;

/** A WGS84 coordinate. Latitude first, unlike GeoJSON. */
public record LatLon(double lat, double lon) {}
