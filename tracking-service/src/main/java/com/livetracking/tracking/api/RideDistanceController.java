package com.livetracking.tracking.api;

import com.livetracking.contracts.internal.DrivenDistanceRequest;
import com.livetracking.contracts.internal.DrivenDistanceResponse;
import com.livetracking.contracts.internal.InternalPaths;
import com.livetracking.tracking.position.TrackingDataService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RideDistanceController {
    private final TrackingDataService service;

    public RideDistanceController(TrackingDataService service) {
        this.service = service;
    }

    @PostMapping(InternalPaths.RIDES_DRIVEN_DISTANCE)
    public List<DrivenDistanceResponse> drivenDistances(@Valid @RequestBody DrivenDistanceRequest request) {
        return service.drivenDistances(request.rideIds());
    }
}
