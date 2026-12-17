package com.livetracking.contracts.event;

import com.livetracking.contracts.common.LatLon;
import java.util.List;
import java.util.UUID;

/**
 * Published by fleet-service under {@link Events#RIDE_STARTED} when a driver starts a ride. Consumed by the GPS
 * simulator (to drive the route) and by tracking-service. driverUserId is the auth user id of the driver, not the
 * fleet driver id.
 *
 * @param rideId       the ride being started
 * @param vehicleId    the truck assigned to the ride
 * @param driverUserId the auth user id of the assigned driver
 * @param route        the planned path, ordered from origin to destination
 * @param distanceM    planned route length in metres
 * @param durationS    planned route duration in seconds
 */
public record RideStartedEvent(
        UUID rideId,
        UUID vehicleId,
        UUID driverUserId,
        List<LatLon> route,
        double distanceM,
        double durationS) {}
