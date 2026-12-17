package com.livetracking.tracking.api;

import com.livetracking.contracts.api.tracking.RideTrackResponse;
import com.livetracking.contracts.common.Role;
import com.livetracking.tracking.position.TrackingDataService;
import com.livetracking.tracking.position.TrackingRepository;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoint for the recorded route of a ride, reached through the gateway. A DISPATCHER may read any
 * ride; a DRIVER only the rides they drove (see {@code SecurityConfiguration} for the role rule).
 */
@RestController
@RequestMapping("/api/tracking/rides")
public class TrackingController {
    /** Used to load the ride row for the ownership check. */
    private final TrackingRepository repository;
    /** Domain service that returns the recorded points. */
    private final TrackingDataService service;

    /**
     * Creates the controller.
     *
     * @param repository repository used to look the ride up; not {@code null}
     * @param service    domain service used to load the track; not {@code null}
     */
    public TrackingController(TrackingRepository repository, TrackingDataService service) {
        this.repository = repository;
        this.service = service;
    }

    /**
     * Returns the recorded track of a ride.
     *
     * @param rideId         identifier of the ride, taken from the path; must be a valid UUID
     * @param authentication the caller's validated JWT; its subject is the user id, its authorities carry the role
     * @return the ride id with its points in recording order
     * @throws TrackingNotFoundException  if no tracking record exists for {@code rideId} (HTTP 404)
     * @throws TrackingForbiddenException if the caller is a DRIVER and the ride belongs to another driver
     *                                    (HTTP 403)
     */
    @GetMapping("/{rideId}/track")
    public RideTrackResponse track(@PathVariable UUID rideId, JwtAuthenticationToken authentication) {
        var ride = repository.findRide(rideId)
                .orElseThrow(() -> new TrackingNotFoundException("Ride track was not found."));
        if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + Role.DRIVER))) {
            if (!ride.driverId().toString().equals(authentication.getName())) {
                throw new TrackingForbiddenException("You cannot view another driver's ride.");
            }
        }
        return service.rideTrack(rideId);
    }
}
