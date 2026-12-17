package com.livetracking.fleet.vehicle;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to the {@code vehicles} table of {@code fleet_db}. */
public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    /**
     * Checks whether a plate is already taken.
     *
     * @param plate plate in normalised form (trimmed, upper-case)
     * @return {@code true} when some vehicle has exactly that plate
     */
    boolean existsByPlate(String plate);

    /**
     * Checks whether a plate is taken by a vehicle other than the given one; used when editing.
     *
     * @param plate plate in normalised form (trimmed, upper-case)
     * @param id id of the vehicle being edited, excluded from the search
     * @return {@code true} when a different vehicle has exactly that plate
     */
    boolean existsByPlateAndIdNot(String plate, UUID id);
}
