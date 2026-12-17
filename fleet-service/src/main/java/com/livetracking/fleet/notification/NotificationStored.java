package com.livetracking.fleet.notification;

import com.livetracking.contracts.api.fleet.NotificationResponse;

/**
 * Spring application event published inside the transaction that stored a notification.
 *
 * @param notification the stored notification as it will be pushed to dispatchers
 */
public record NotificationStored(NotificationResponse notification) {}
