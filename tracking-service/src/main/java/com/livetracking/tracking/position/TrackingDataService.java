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

/**
 * Domain service of tracking-service: persists positions and ride lifecycle in {@code tracking_db} (PostGIS) and
 * pushes live positions to STOMP subscribers. It is called by {@code TrackingEventListener} for RabbitMQ events and
 * by the REST controllers for queries. Write methods run in one transaction each.
 */
@Service
public class TrackingDataService {
    /** Persistence layer for positions, ride points and tracked rides. */
    private final TrackingRepository repository;
    /** Sends messages to the STOMP simple broker ({@code /topic/**}). */
    private final SimpMessagingTemplate messaging;

    /**
     * Creates the service.
     *
     * @param repository persistence layer; not {@code null}
     * @param messaging  STOMP messaging template used to broadcast positions; not {@code null}
     */
    public TrackingDataService(TrackingRepository repository, SimpMessagingTemplate messaging) {
        this.repository = repository;
        this.messaging = messaging;
    }

    /**
     * Stores a GPS fix and broadcasts it: the latest-position row is upserted, the fix is appended to the ride
     * track when it belongs to a ride, and it is sent to {@code /topic/positions} (dispatchers) and, for a ride
     * with a known driver, to that driver's topic.
     *
     * @param event the GPS fix from the simulator; not {@code null}; {@code rideId} and {@code driverUserId} are
     *              {@code null} while the vehicle is idle
     * @throws org.springframework.dao.DataAccessException if a database write fails; the transaction rolls back
     *                                                     and nothing is broadcast
     */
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

    /**
     * Records that a ride has started; a repeated event for the same ride is ignored.
     *
     * @param rideId    identifier of the ride; not {@code null}
     * @param vehicleId vehicle assigned to the ride; not {@code null}
     * @param driverId  user id of the driver; not {@code null}
     * @param startedAt start instant to store; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the insert fails
     */
    @Transactional
    public void startRide(UUID rideId, UUID vehicleId, UUID driverId, Instant startedAt) {
        repository.startRide(rideId, vehicleId, driverId, startedAt);
    }

    /**
     * Marks a ride as completed; a ride that is unknown or already completed is left unchanged.
     *
     * @param rideId      identifier of the ride; not {@code null}
     * @param completedAt completion instant to store; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the update fails
     */
    @Transactional
    public void completeRide(UUID rideId, Instant completedAt) {
        repository.completeRide(rideId, completedAt);
    }

    /**
     * Reacts to a simulator restart by discarding the rides that were still in progress, together with their
     * points, because the restarted simulator no longer drives them.
     *
     * @throws org.springframework.dao.DataAccessException if a delete fails
     */
    @Transactional
    public void simulatorStarted() {
        repository.resetIncompleteRides();
    }

    /**
     * Forgets the last known position of a deleted vehicle so it no longer appears in proximity results.
     *
     * @param vehicleId identifier of the deleted vehicle; not {@code null}
     * @throws org.springframework.dao.DataAccessException if the delete fails
     */
    @Transactional
    public void deleteVehicle(UUID vehicleId) {
        repository.deleteVehicle(vehicleId);
    }

    /**
     * Loads the recorded route of a ride.
     *
     * @param rideId identifier of the ride; not {@code null}
     * @return the ride id with its points in recording order; the list is empty if nothing was recorded
     */
    public RideTrackResponse rideTrack(UUID rideId) {
        return new RideTrackResponse(rideId, repository.findRidePoints(rideId));
    }

    /**
     * Ranks candidate vehicles by distance from a point.
     *
     * @param lat             latitude of the reference point in degrees; finite, within -90..90
     * @param lon             longitude of the reference point in degrees; finite, within -180..180
     * @param vehicleIds      candidate vehicle ids; not {@code null}
     * @param maxVehicleCount largest number of candidates accepted; positive
     * @return the candidates nearest first; those without a stored position come last with a {@code null} distance
     * @throws IllegalArgumentException if the coordinates are out of range, {@code vehicleIds} is {@code null}, or
     *                                  it holds more than {@code maxVehicleCount} ids
     */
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

    /**
     * Computes how far each ride has actually been driven.
     *
     * @param rideIds ride ids to measure; not {@code null}
     * @return one entry per ride with at least two recorded points; other rides are omitted
     */
    public List<com.livetracking.contracts.internal.DrivenDistanceResponse> drivenDistances(List<UUID> rideIds) {
        return repository.drivenDistances(rideIds);
    }
}
