package com.livetracking.fleet.vehicle;

import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InternalVehicleController {

    private final VehicleRepository vehicleRepository;

    public InternalVehicleController(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @GetMapping(InternalPaths.VEHICLES)
    @Transactional(readOnly = true)
    public List<InternalVehicleResponse> list() {
        return vehicleRepository.findAll().stream()
                .map(v -> new InternalVehicleResponse(v.getId(), v.getDepotLat(), v.getDepotLon()))
                .toList();
    }
}
