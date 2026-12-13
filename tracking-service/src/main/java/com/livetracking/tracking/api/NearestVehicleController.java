package com.livetracking.tracking.api;

import com.livetracking.contracts.internal.NearestVehicleResponse;
import com.livetracking.contracts.internal.NearestVehiclesRequest;
import com.livetracking.tracking.position.TrackingDataService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NearestVehicleController {
    private final TrackingDataService service;
    private final int maxVehicleCount;

    public NearestVehicleController(TrackingDataService service,
            @Value("${tracking.nearest-max-vehicles:500}") int maxVehicleCount) {
        this.service = service;
        this.maxVehicleCount = maxVehicleCount;
    }

    @PostMapping("/internal/vehicles/nearest")
    public List<NearestVehicleResponse> nearest(@Valid @RequestBody NearestVehiclesRequest request) {
        return service.nearest(request.lat(), request.lon(), request.vehicleIds(), maxVehicleCount);
    }
}
