package com.livetracking.contracts.event;

import com.livetracking.contracts.api.fleet.NotificationResponse;

/** Published by fleet-service after a notification is stored; tracking-service relays it to /topic/notifications. */
public record NotificationCreatedEvent(NotificationResponse notification) {}
