package com.livetracking.contracts.api.tracking;

import java.time.Instant;
import java.util.UUID;

/**
 * The live message pushed to browsers over STOMP (see {@link Topics}). rideId is null while the truck is idle.
 *
 * @param vehicleId  the truck the position belongs to
 * @param rideId     the ride in progress, or null while the truck is idle
 * @param lat        latitude in degrees
 * @param lon        longitude in degrees
 * @param heading    direction of travel in degrees clockwise from north
 * @param speedKmh   speed in kilometres per hour
 * @param recordedAt the moment the position was recorded
 */
public record PositionMessage(
        UUID vehicleId,
        UUID rideId,
        double lat,
        double lon,
        double heading,
        double speedKmh,
        Instant recordedAt) {}
