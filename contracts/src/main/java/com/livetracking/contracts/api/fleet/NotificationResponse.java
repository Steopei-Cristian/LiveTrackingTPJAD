package com.livetracking.contracts.api.fleet;

import java.time.Instant;
import java.util.UUID;

/**
 * A dispatcher notification. Also the payload sent live on /topic/notifications.
 *
 * @param id        the notification id
 * @param type      what happened
 * @param rideId    the ride concerned
 * @param vehicleId the truck concerned
 * @param title     short headline
 * @param body      longer text
 * @param createdAt when the notification was stored
 * @param read      true once a dispatcher has marked it read
 */
public record NotificationResponse(
        UUID id,
        NotificationType type,
        UUID rideId,
        UUID vehicleId,
        String title,
        String body,
        Instant createdAt,
        boolean read) {}
