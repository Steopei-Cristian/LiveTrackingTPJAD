package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.RideResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for the logged-in driver's own rides under {@code /api/rides}.
 *
 * <p>Restricted to the {@code DRIVER} role by {@code SecurityConfig} (these paths are matched before the
 * dispatcher rule for {@code /api/rides/**}). The caller is identified by the JWT subject, which is the
 * auth-service user id; it is mapped to a driver profile inside {@link DriverRideService}.
 */
@RestController
@RequestMapping("/api/rides")
public class DriverRideController {

    /** Business logic behind the endpoints. */
    private final DriverRideService driverRideService;

    /**
     * Creates the controller.
     *
     * @param driverRideService service that implements the operations; must not be null
     */
    public DriverRideController(DriverRideService driverRideService) {
        this.driverRideService = driverRideService;
    }

    /**
     * {@code GET /api/rides/current}: returns the driver's active ride.
     *
     * @param auth the authenticated JWT; its name is the auth user id as a UUID
     * @return the ride in progress, or else the oldest planned ride assigned to the driver
     * @throws com.livetracking.fleet.common.ForbiddenException when the caller has no driver profile (HTTP 403)
     * @throws com.livetracking.fleet.common.NotFoundException when no ride is assigned to the driver (HTTP 404)
     */
    @GetMapping("/current")
    public RideResponse current(JwtAuthenticationToken auth) {
        return driverRideService.current(UUID.fromString(auth.getName()));
    }

    /**
     * {@code GET /api/rides/history}: lists the driver's completed rides.
     *
     * @param auth the authenticated JWT; its name is the auth user id as a UUID
     * @return completed rides, most recently completed first; empty when there are none
     * @throws com.livetracking.fleet.common.ForbiddenException when the caller has no driver profile (HTTP 403)
     */
    @GetMapping("/history")
    public List<RideResponse> history(JwtAuthenticationToken auth) {
        return driverRideService.history(UUID.fromString(auth.getName()));
    }

    /**
     * {@code POST /api/rides/{id}/start}: starts a ride assigned to the caller.
     *
     * @param id id of the ride to start, taken from the path
     * @param auth the authenticated JWT; its name is the auth user id as a UUID
     * @return the ride, now in progress
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.ForbiddenException when the caller has no driver profile or the ride
     *     is assigned to another driver (HTTP 403)
     * @throws com.livetracking.fleet.common.ConflictException when the ride already started, lacks a truck or
     *     driver, the truck or driver is busy, or a concurrent change won the race (HTTP 409)
     */
    @PostMapping("/{id}/start")
    public RideResponse start(@PathVariable UUID id, JwtAuthenticationToken auth) {
        return driverRideService.start(id, UUID.fromString(auth.getName()));
    }
}
