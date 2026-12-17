package com.livetracking.contracts.api.fleet;

import java.time.Instant;
import java.util.UUID;

/** A dispatcher notification. Also the payload sent live on /topic/notifications. */
public record NotificationResponse(
        UUID id,
        NotificationType type,
        UUID rideId,
        UUID vehicleId,
        String title,
        String body,
        Instant createdAt,
        boolean read) {}
