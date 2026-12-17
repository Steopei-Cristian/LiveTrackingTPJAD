package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal, service-to-service view of the fleet: lists every truck with its depot coordinates.
 *
 * <p>Served on {@code /internal/vehicles}, which is open in the security configuration but never routed by the
 * gateway; the gps-simulator calls it at start-up to learn which trucks exist. Reads {@code fleet_db}.
 */
@RestController
public class InternalVehicleController {

    /** Source of the vehicles. */
    private final VehicleRepository vehicleRepository;

    /**
     * Creates the controller.
     *
     * @param vehicleRepository repository read for the vehicle list; must not be null
     */
    public InternalVehicleController(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    /**
     * Lists every vehicle with its depot position.
     *
     * @return one entry per vehicle (id, depot latitude, depot longitude), in no guaranteed order; empty when the
     *     fleet is empty
     */
    @GetMapping(InternalPaths.VEHICLES)
    @Transactional(readOnly = true)
    public List<InternalVehicleResponse> list() {
        return vehicleRepository.findAll().stream()
                .map(v -> new InternalVehicleResponse(v.getId(), v.getDepotLat(), v.getDepotLon()))
                .toList();
    }
}
