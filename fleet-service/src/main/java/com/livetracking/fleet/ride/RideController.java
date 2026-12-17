package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.AssignmentRequest;
import com.livetracking.contracts.api.fleet.RideRequest;
import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.RideStatus;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dispatcher REST API for planning rides under {@code /api/rides}.
 *
 * <p>Restricted to the {@code DISPATCHER} role by {@code SecurityConfig}; the driver-only paths
 * ({@code /current}, {@code /history}, {@code /{id}/start}) are handled by {@link DriverRideController}. All work is
 * delegated to {@link RideService}.
 */
@RestController
@RequestMapping("/api/rides")
public class RideController {

    /** Business logic behind the endpoints. */
    private final RideService rideService;

    /**
     * Creates the controller.
     *
     * @param rideService service that implements the operations; must not be null
     */
    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    /**
     * {@code GET /api/rides}: lists rides, optionally of one status.
     *
     * @param status optional query parameter {@code status} ({@code PLANNED}, {@code IN_PROGRESS} or
     *     {@code COMPLETED}); an unknown value gives HTTP 400; when absent every ride is returned
     * @return matching rides, newest first
     */
    @GetMapping
    public List<RideResponse> list(@RequestParam(required = false) RideStatus status) {
        return rideService.list(status);
    }

    /**
     * {@code GET /api/rides/{id}}: returns one ride.
     *
     * @param id id of the ride, taken from the path
     * @return the ride
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     */
    @GetMapping("/{id}")
    public RideResponse get(@PathVariable UUID id) {
        return rideService.get(id);
    }

    /**
     * {@code POST /api/rides}: plans a new ride and computes its route.
     *
     * @param request body with origin and destination places; validated ({@code @Valid}), a violation gives
     *     HTTP 400
     * @return the created planned ride, with HTTP 201
     * @throws com.livetracking.fleet.common.ConflictException when Mapbox finds no route between the points
     *     (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when the Mapbox token is missing or Mapbox fails
     *     (HTTP 502)
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RideResponse create(@Valid @RequestBody RideRequest request) {
        return rideService.create(request);
    }

    /**
     * {@code PUT /api/rides/{id}}: changes the origin and destination of a planned ride.
     *
     * @param id id of the ride to change, taken from the path
     * @param request new places; validated ({@code @Valid}), a violation gives HTTP 400
     * @return the updated ride; the route is recomputed only when a coordinate changed
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when the ride is not planned, or Mapbox finds no
     *     route (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when the Mapbox token is missing or Mapbox fails
     *     (HTTP 502)
     */
    @PutMapping("/{id}")
    public RideResponse update(@PathVariable UUID id, @Valid @RequestBody RideRequest request) {
        return rideService.update(id, request);
    }

    /**
     * {@code PUT /api/rides/{id}/assignment}: assigns a truck and a driver to a planned ride.
     *
     * @param id id of the ride, taken from the path
     * @param request body with the vehicle id and driver id; validated ({@code @Valid}), a violation gives
     *     HTTP 400
     * @return the updated ride
     * @throws com.livetracking.fleet.common.NotFoundException when the ride, the vehicle or the driver does not
     *     exist (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when the ride is not planned (HTTP 409)
     */
    @PutMapping("/{id}/assignment")
    public RideResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignmentRequest request) {
        return rideService.assign(id, request);
    }

    /**
     * {@code DELETE /api/rides/{id}}: deletes a planned ride.
     *
     * @param id id of the ride to delete, taken from the path
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ConflictException when the ride is not planned (HTTP 409)
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        rideService.delete(id);
    }
}
