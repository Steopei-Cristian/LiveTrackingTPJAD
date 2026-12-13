package com.livetracking.fleet.ride;

import com.livetracking.contracts.common.RideStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRepository extends JpaRepository<Ride, UUID> {

    List<Ride> findByStatusOrderByCreatedAtDesc(RideStatus status);

    List<Ride> findAllByOrderByCreatedAtDesc();

    Optional<Ride> findFirstByDriverIdAndStatusOrderByCreatedAtAsc(UUID driverId, RideStatus status);

    List<Ride> findByDriverIdAndStatusOrderByCompletedAtDesc(UUID driverId, RideStatus status);

    boolean existsByVehicleIdAndStatus(UUID vehicleId, RideStatus status);

    boolean existsByDriverIdAndStatus(UUID driverId, RideStatus status);

    List<Ride> findByStatus(RideStatus status);

    long countByStatus(RideStatus status);
}
