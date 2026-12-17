package com.livetracking.fleet.notification;

import com.livetracking.contracts.api.fleet.NotificationListResponse;
import com.livetracking.contracts.api.fleet.NotificationResponse;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for the dispatchers' notification inbox under {@code /api/notifications}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}. Notifications are shared by all
 * dispatchers: reading one marks it read for everybody. Work is delegated to {@link NotificationService}.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    /** Business logic behind the endpoints. */
    private final NotificationService notificationService;

    /**
     * Creates the controller.
     *
     * @param notificationService service that implements the operations; must not be null
     */
    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * {@code GET /api/notifications}: returns the newest notifications and the unread count.
     *
     * @return up to 50 notifications, newest first, with the number of unread ones over all notifications
     */
    @GetMapping
    public NotificationListResponse list() {
        return notificationService.list();
    }

    /**
     * {@code POST /api/notifications/{id}/read}: marks one notification read.
     *
     * @param id id of the notification, taken from the path
     * @return the notification; an already read one keeps its original read state
     * @throws com.livetracking.fleet.common.NotFoundException when no notification has that id (HTTP 404)
     */
    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable UUID id) {
        return notificationService.markRead(id);
    }

    /** {@code POST /api/notifications/read-all}: marks every unread notification read; answers HTTP 204. */
    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notificationService.markAllRead();
    }
}
