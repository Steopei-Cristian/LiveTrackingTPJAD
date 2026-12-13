package com.livetracking.tracking.position;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.livetracking.contracts.api.tracking.PositionMessage;
import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.event.GpsPositionEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class TrackingDataServiceTest {
    private final TrackingRepository repository = Mockito.mock(TrackingRepository.class);
    private final SimpMessagingTemplate messaging = Mockito.mock(SimpMessagingTemplate.class);
    private TrackingDataService service;

    @BeforeEach
    void setUp() {
        service = new TrackingDataService(repository, messaging);
    }

    @Test
    void idlePositionUpdatesLatestAndBroadcastsOnlyToGlobalTopic() {
        var vehicleId = UUID.randomUUID();
        var recordedAt = Instant.parse("2026-12-13T10:00:00Z");
        var event = new GpsPositionEvent(vehicleId, null, null, 46.77, 23.62, 42, 0, recordedAt);
        var expected = new PositionMessage(vehicleId, null, 46.77, 23.62, 42, 0, recordedAt);

        service.recordPosition(event);

        verify(repository).upsertPosition(vehicleId, 46.77, 23.62, 42, 0, null, null, recordedAt);
        verify(repository, never()).appendRidePoint(Mockito.any(), Mockito.any(), Mockito.anyDouble(),
                Mockito.anyDouble(), Mockito.anyDouble(), Mockito.anyDouble(), Mockito.any());
        verify(messaging).convertAndSend(Topics.POSITIONS, expected);
        verify(messaging, never()).convertAndSend(Mockito.startsWith("/topic/drivers/"),
                Mockito.any(PositionMessage.class));
    }

    @Test
    void activePositionIsRecordedAndBroadcastToGlobalAndDriversTopics() {
        var vehicleId = UUID.randomUUID();
        var rideId = UUID.randomUUID();
        var driverId = UUID.randomUUID();
        var recordedAt = Instant.parse("2026-12-13T10:00:01Z");
        var event = new GpsPositionEvent(vehicleId, rideId, driverId, 46.78, 23.63, 180, 55, recordedAt);
        var expected = new PositionMessage(vehicleId, rideId, 46.78, 23.63, 180, 55, recordedAt);

        service.recordPosition(event);

        verify(repository).upsertPosition(vehicleId, 46.78, 23.63, 180, 55, rideId, driverId, recordedAt);
        verify(repository).appendRidePoint(rideId, vehicleId, 46.78, 23.63, 180, 55, recordedAt);
        verify(messaging).convertAndSend(Topics.POSITIONS, expected);
        verify(messaging).convertAndSend(Topics.driver(driverId), expected);
    }
}
