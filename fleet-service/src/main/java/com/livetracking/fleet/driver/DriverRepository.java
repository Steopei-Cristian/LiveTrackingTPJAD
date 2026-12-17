package com.livetracking.fleet.driver;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to the {@code drivers} table of {@code fleet_db}. */
public interface DriverRepository extends JpaRepository<Driver, UUID> {

    /**
     * Finds the driver profile that belongs to a logged-in user.
     *
     * @param userId auth-service user id, i.e. the JWT subject
     * @return the driver, or empty when the user has no driver profile (for example a dispatcher)
     */
    Optional<Driver> findByUserId(UUID userId);
}
