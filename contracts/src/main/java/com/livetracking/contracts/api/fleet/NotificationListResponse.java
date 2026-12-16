package com.livetracking.contracts.api.fleet;

import java.util.List;

/** The newest notifications, newest first, and the unread count over all notifications. */
public record NotificationListResponse(long unreadCount, List<NotificationResponse> notifications) {}
