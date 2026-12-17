package com.livetracking.contracts.event;

import java.time.Instant;
import java.util.UUID;

/**
 * One GPS sample of a truck, published by the GPS simulator on every tick under {@link Events#GPS_POSITION} and
 * consumed by tracking-service, which stores it and pushes it to browsers. rideId and driverUserId are null while
 * the truck is idle.
 *
 * @param vehicleId    the truck the sample belongs to
 * @param rideId       the ride in progress, or null while the truck is idle
 * @param driverUserId the auth user id of the driver on that ride, or null while the truck is idle
 * @param lat          latitude in degrees
 * @param lon          longitude in degrees
 * @param heading      direction of travel in degrees clockwise from north
 * @param speedKmh     speed in kilometres per hour
 * @param recordedAt   the moment the sample was taken
 */
public record GpsPositionEvent(
        UUID vehicleId,
        UUID rideId,
        UUID driverUserId,
        double lat,
        double lon,
        double heading,
        double speedKmh,
        Instant recordedAt) {}
