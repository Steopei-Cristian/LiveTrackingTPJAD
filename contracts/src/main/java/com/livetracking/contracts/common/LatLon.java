package com.livetracking.contracts.common;

/**
 * A WGS84 coordinate. Latitude first, unlike GeoJSON.
 *
 * @param lat latitude in degrees, -90 to 90
 * @param lon longitude in degrees, -180 to 180
 */
public record LatLon(double lat, double lon) {}
