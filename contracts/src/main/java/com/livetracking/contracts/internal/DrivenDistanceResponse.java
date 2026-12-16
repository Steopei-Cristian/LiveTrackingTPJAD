package com.livetracking.contracts.internal;

import java.util.UUID;

/** Length in metres of the path driven on a ride, measured from its GPS points. */
public record DrivenDistanceResponse(UUID rideId, double drivenM) {}
