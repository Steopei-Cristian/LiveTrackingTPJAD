package com.livetracking.tracking.messaging;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.livetracking.contracts.api.fleet.NotificationResponse;
import com.livetracking.contracts.api.fleet.NotificationType;
import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.event.NotificationCreatedEvent;
import com.livetracking.tracking.position.TrackingDataService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class NotificationRelayTest {

    private SimpMessagingTemplate messaging;
    private TrackingEventListener listener;

    @BeforeEach
    void setUp() {
        messaging = mock(SimpMessagingTemplate.class);
        listener = new TrackingEventListener(mock(TrackingDataService.class), Clock.systemUTC(), messaging);
    }

    @Test
    void sendsTheNotificationToTheDispatcherTopic() {
        NotificationResponse notification = new NotificationResponse(
                UUID.randomUUID(),
                NotificationType.RIDE_STARTED,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Ride started",
                "Andrei Pop · CJ-02-TRK · A → B",
                Instant.parse("2026-12-16T14:05:01Z"),
                false);

        listener.onNotificationCreated(new NotificationCreatedEvent(notification));

        verify(messaging).convertAndSend(Topics.NOTIFICATIONS, notification);
    }

    @Test
    void ignoresAnEventWithoutANotification() {
        listener.onNotificationCreated(new NotificationCreatedEvent(null));
        listener.onNotificationCreated(null);

        verifyNoInteractions(messaging);
    }
}
