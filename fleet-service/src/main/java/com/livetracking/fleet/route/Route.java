package com.livetracking.fleet.route;

import com.livetracking.contracts.common.LatLon;
import java.util.List;

public record Route(List<LatLon> points, double distanceM, double durationS) {}
