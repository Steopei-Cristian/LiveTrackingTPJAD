package com.livetracking.fleet.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data access to the {@code notifications} table of {@code fleet_db}. */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Returns the newest notifications.
     *
     * @return up to 50 notifications, newest first
     */
    List<Notification> findTop50ByOrderByCreatedAtDesc();

    /**
     * Counts the notifications nobody has read yet.
     *
     * @return number of notifications whose read time is null
     */
    long countByReadAtIsNull();

    /**
     * Marks every unread notification read in a single statement.
     *
     * @param now read time to store on the notifications that were unread
     * @return how many notifications were updated
     */
    @Modifying
    @Query("update Notification n set n.readAt = :now where n.readAt is null")
    int markAllRead(@Param("now") Instant now);
}
