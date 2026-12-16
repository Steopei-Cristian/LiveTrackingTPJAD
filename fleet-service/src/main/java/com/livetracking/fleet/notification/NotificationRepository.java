package com.livetracking.fleet.notification;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findTop50ByOrderByCreatedAtDesc();

    long countByReadAtIsNull();

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.readAt is null")
    int markAllRead(@Param("now") Instant now);
}
