package com.livetracking.contracts.api.fleet;

import java.util.List;

/**
 * The newest notifications, newest first, and the unread count over all notifications. Returned by fleet-service
 * to the dispatcher.
 *
 * @param unreadCount   number of unread notifications in total, not only in the returned list
 * @param notifications the newest notifications, newest first
 */
public record NotificationListResponse(long unreadCount, List<NotificationResponse> notifications) {}
