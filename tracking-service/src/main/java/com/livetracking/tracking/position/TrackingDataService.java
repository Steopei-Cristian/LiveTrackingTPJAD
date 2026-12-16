package com.livetracking.tracking.position;

import com.livetracking.contracts.api.tracking.PositionMessage;
import com.livetracking.contracts.api.tracking.RideTrackResponse;
import com.livetracking.contracts.api.tracking.Topics;
import com.livetracking.contracts.event.GpsPositionEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingDataService {
    private final TrackingRepository repository;
    private final SimpMessagingTemplate messaging;

    public TrackingDataService(TrackingRepository repository, SimpMessagingTemplate messaging) {
        this.repository = repository;
        this.messaging = messaging;
    }

    @Transactional
    public void recordPosition(GpsPositionEvent event) {
        repository.upsertPosition(event.vehicleId(), event.lat(), event.lon(), event.heading(), event.speedKmh(),
                event.rideId(), event.driverUserId(), event.recordedAt());
        if (event.rideId() != null) {
            repository.appendRidePoint(event.rideId(), event.vehicleId(), event.lat(), event.lon(), event.heading(),
                    event.speedKmh(), event.recordedAt());
        }
        var message = new PositionMessage(event.vehicleId(), event.rideId(), event.lat(), event.lon(),
                event.heading(), event.speedKmh(), event.recordedAt());
        messaging.convertAndSend(Topics.POSITIONS, message);
        if (event.rideId() != null && event.driverUserId() != null) {
            messaging.convertAndSend(Topics.driver(event.driverUserId()), message);
        }
    }

    @Transactional
    public void startRide(UUID rideId, UUID vehicleId, UUID driverId, Instant startedAt) {
        repository.startRide(rideId, vehicleId, driverId, startedAt);
    }

    @Transactional
    public void completeRide(UUID rideId, Instant completedAt) {
        repository.completeRide(rideId, completedAt);
    }

    @Transactional
    public void simulatorStarted() {
        repository.resetIncompleteRides();
    }

    @Transactional
    public void deleteVehicle(UUID vehicleId) {
        repository.deleteVehicle(vehicleId);
    }

    public RideTrackResponse rideTrack(UUID rideId) {
        return new RideTrackResponse(rideId, repository.findRidePoints(rideId));
    }

    public List<com.livetracking.contracts.internal.NearestVehicleResponse> nearest(
            double lat, double lon, List<UUID> vehicleIds, int maxVehicleCount) {
        if (!Double.isFinite(lat) || lat < -90 || lat > 90 || !Double.isFinite(lon) || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Latitude or longitude is out of range.");
        }
        if (vehicleIds == null || vehicleIds.size() > maxVehicleCount) {
            throw new IllegalArgumentException("A maximum of " + maxVehicleCount + " vehicles may be requested.");
        }
        return repository.nearest(lat, lon, vehicleIds);
    }

    public List<com.livetracking.contracts.internal.DrivenDistanceResponse> drivenDistances(List<UUID> rideIds) {
        return repository.drivenDistances(rideIds);
    }
}
