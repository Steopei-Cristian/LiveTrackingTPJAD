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

/**
 * Internal endpoint that ranks candidate vehicles by distance to a point, using the PostGIS positions in
 * {@code tracking_db}. It lives under {@code /internal} and is called only by fleet-service when suggesting a
 * vehicle for a ride; the gateway does not route it and no JWT is required.
 */
@RestController
public class NearestVehicleController {
    /** Domain service that runs the proximity query. */
    private final TrackingDataService service;
    /** Upper bound on the number of vehicle ids per request ({@code tracking.nearest-max-vehicles}, default 500). */
    private final int maxVehicleCount;

    /**
     * Creates the controller.
     *
     * @param service         domain service used to rank vehicles; not {@code null}
     * @param maxVehicleCount maximum number of vehicle ids accepted per request, from
     *                        {@code tracking.nearest-max-vehicles} (default 500); positive
     */
    public NearestVehicleController(TrackingDataService service,
            @Value("${tracking.nearest-max-vehicles:500}") int maxVehicleCount) {
        this.service = service;
        this.maxVehicleCount = maxVehicleCount;
    }

    /**
     * Returns the requested vehicles ordered by distance from the given point.
     *
     * @param request body with the reference point and the candidate vehicle ids; a body that fails validation
     *                is rejected with HTTP 400 before this method runs
     * @return the candidates nearest first; vehicles without a known position come last with a {@code null}
     *         distance
     * @throws IllegalArgumentException if latitude or longitude is out of range or more than the allowed number
     *         of vehicle ids is sent (HTTP 400)
     */
    @PostMapping("/internal/vehicles/nearest")
    public List<NearestVehicleResponse> nearest(@Valid @RequestBody NearestVehiclesRequest request) {
        return service.nearest(request.lat(), request.lon(), request.vehicleIds(), maxVehicleCount);
    }
}
