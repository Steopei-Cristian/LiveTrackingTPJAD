package com.livetracking.fleet.ride;

import com.livetracking.contracts.common.RideStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to the {@code rides} table of {@code fleet_db}; every query is derived from its method name. */
public interface RideRepository extends JpaRepository<Ride, UUID> {

    /**
     * Lists rides of one status, newest first.
     *
     * @param status status to match
     * @return matching rides ordered by creation time, descending
     */
    List<Ride> findByStatusOrderByCreatedAtDesc(RideStatus status);

    /**
     * Lists all rides, newest first.
     *
     * @return every ride ordered by creation time, descending
     */
    List<Ride> findAllByOrderByCreatedAtDesc();

    /**
     * Finds a driver's oldest ride of a given status.
     *
     * @param driverId fleet driver id
     * @param status status to match
     * @return the earliest-created matching ride, or empty when there is none
     */
    Optional<Ride> findFirstByDriverIdAndStatusOrderByCreatedAtAsc(UUID driverId, RideStatus status);

    /**
     * Lists a driver's rides of one status, most recently completed first.
     *
     * @param driverId fleet driver id
     * @param status status to match (in practice {@code COMPLETED})
     * @return matching rides ordered by completion time, descending
     */
    List<Ride> findByDriverIdAndStatusOrderByCompletedAtDesc(UUID driverId, RideStatus status);

    /**
     * Checks whether a vehicle has any ride in a status.
     *
     * @param vehicleId vehicle id
     * @param status status to match
     * @return {@code true} when at least one such ride exists
     */
    boolean existsByVehicleIdAndStatus(UUID vehicleId, RideStatus status);

    /**
     * Checks whether a driver has any ride in a status.
     *
     * @param driverId fleet driver id
     * @param status status to match
     * @return {@code true} when at least one such ride exists
     */
    boolean existsByDriverIdAndStatus(UUID driverId, RideStatus status);

    /**
     * Lists rides of one status in no particular order.
     *
     * @param status status to match
     * @return matching rides
     */
    List<Ride> findByStatus(RideStatus status);

    /**
     * Counts rides of one status.
     *
     * @param status status to match
     * @return number of matching rides
     */
    long countByStatus(RideStatus status);

    /**
     * Counts a driver's rides of one status.
     *
     * @param status status to match
     * @param driverId fleet driver id
     * @return number of matching rides
     */
    long countByStatusAndDriverId(RideStatus status, UUID driverId);

    /**
     * Lists rides of one status completed inside a half-open time window.
     *
     * @param status status to match (in practice {@code COMPLETED})
     * @param fromInclusive start of the window; rides completed exactly at this instant are included
     * @param toExclusive end of the window; rides completed exactly at this instant are excluded
     * @return matching rides, in no particular order
     */
    List<Ride> findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
            RideStatus status, Instant fromInclusive, Instant toExclusive);

    /**
     * Lists one driver's rides of a status completed inside a half-open time window.
     *
     * @param status status to match (in practice {@code COMPLETED})
     * @param driverId fleet driver id
     * @param fromInclusive start of the window; rides completed exactly at this instant are included
     * @param toExclusive end of the window; rides completed exactly at this instant are excluded
     * @return matching rides, in no particular order
     */
    List<Ride> findByStatusAndDriverIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
            RideStatus status, UUID driverId, Instant fromInclusive, Instant toExclusive);

    /**
     * Finds the earliest-completed ride of a status, used to find where statistics begin.
     *
     * @param status status to match (in practice {@code COMPLETED})
     * @return the ride with the smallest completion time, or empty when none matches
     */
    Optional<Ride> findFirstByStatusOrderByCompletedAtAsc(RideStatus status);

    /**
     * Finds one driver's earliest-completed ride of a status.
     *
     * @param status status to match (in practice {@code COMPLETED})
     * @param driverId fleet driver id
     * @return the ride with the smallest completion time, or empty when none matches
     */
    Optional<Ride> findFirstByStatusAndDriverIdOrderByCompletedAtAsc(RideStatus status, UUID driverId);
}
