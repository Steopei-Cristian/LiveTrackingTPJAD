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

/**
 * Internal endpoint that returns the distance actually driven on rides, computed in PostGIS from the recorded ride
 * points. It lives under {@code /internal} and is called only by fleet-service (statistics); the gateway does not
 * route it and no JWT is required.
 */
@RestController
public class RideDistanceController {
    /** Domain service that runs the distance query. */
    private final TrackingDataService service;

    /**
     * Creates the controller.
     *
     * @param service domain service used to read driven distances; not {@code null}
     */
    public RideDistanceController(TrackingDataService service) {
        this.service = service;
    }

    /**
     * Returns the driven distance of each requested ride.
     *
     * @param request body holding the ride ids to measure; a body that fails validation is rejected with HTTP 400
     *                before this method runs
     * @return one entry per ride that has at least two recorded points; rides with fewer points are omitted
     */
    @PostMapping(InternalPaths.RIDES_DRIVEN_DISTANCE)
    public List<DrivenDistanceResponse> drivenDistances(@Valid @RequestBody DrivenDistanceRequest request) {
        return service.drivenDistances(request.rideIds());
    }
}
