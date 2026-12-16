package com.livetracking.fleet.notification;

import com.livetracking.contracts.api.fleet.NotificationResponse;

/** Spring application event published inside the transaction that stored a notification. */
public record NotificationStored(NotificationResponse notification) {}
