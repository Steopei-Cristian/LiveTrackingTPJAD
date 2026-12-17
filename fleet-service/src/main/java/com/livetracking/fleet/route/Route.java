package com.livetracking.fleet.route;

import com.livetracking.contracts.common.LatLon;
import java.util.List;

/**
 * A driving route returned by Mapbox.
 *
 * @param points ordered route geometry from origin to destination, at least two points
 * @param distanceM route length in metres
 * @param durationS expected driving time in seconds
 */
public record Route(List<LatLon> points, double distanceM, double durationS) {}
