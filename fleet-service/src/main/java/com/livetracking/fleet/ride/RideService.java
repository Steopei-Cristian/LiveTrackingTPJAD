package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.AssignmentRequest;
import com.livetracking.contracts.api.fleet.RideRequest;
import com.livetracking.contracts.api.fleet.RideResponse;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.common.ConflictException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.driver.DriverService;
import com.livetracking.fleet.route.Route;
import com.livetracking.fleet.route.RouteClient;
import com.livetracking.fleet.vehicle.VehicleService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dispatcher-side business rules for rides: planning, editing, assigning and deleting.
 *
 * <p>Only {@code PLANNED} rides can be changed; starting and completing belong to {@link DriverRideService}. New
 * and moved rides get their route from Mapbox through {@link RouteClient}. Persists to {@code fleet_db}; used by
 * {@link RideController}, which only the {@code DISPATCHER} role may call.
 */
@Service
public class RideService {

    /** Message of the {@link ConflictException} raised when a non-planned ride is edited, assigned or deleted. */
    private static final String ONLY_PLANNED_CAN_CHANGE = "Only a planned ride can be changed.";

    /** Persistence of rides. */
    private final RideRepository rideRepository;

    /** Mapbox route lookup for new and moved rides. */
    private final RouteClient routeClient;

    /** Used to check that an assigned vehicle exists. */
    private final VehicleService vehicleService;

    /** Used to check that an assigned driver exists. */
    private final DriverService driverService;

    /** Time source for the creation timestamp. */
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param rideRepository ride persistence; must not be null
     * @param routeClient route lookup against Mapbox; must not be null
     * @param vehicleService vehicle lookup; must not be null
     * @param driverService driver lookup; must not be null
     * @param clock time source; must not be null
     */
    public RideService(
            RideRepository rideRepository,
            RouteClient routeClient,
            VehicleService vehicleService,
            DriverService driverService,
            Clock clock) {
        this.rideRepository = rideRepository;
        this.routeClient = routeClient;
        this.vehicleService = vehicleService;
        this.driverService = driverService;
        this.clock = clock;
    }

    /**
     * Lists rides, optionally of one status.
     *
     * @param statusOrNull status filter, or null for all rides
     * @return matching rides, newest first
     */
    @Transactional(readOnly = true)
    public List<RideResponse> list(RideStatus statusOrNull) {
        List<Ride> rides = statusOrNull == null
                ? rideRepository.findAllByOrderByCreatedAtDesc()
                : rideRepository.findByStatusOrderByCreatedAtDesc(statusOrNull);
        return rides.stream().map(RideMapper::toResponse).toList();
    }

    /**
     * Returns one ride.
     *
     * @param id id of the ride
     * @return the ride
     * @throws NotFoundException when no ride has that id (HTTP 404)
     */
    @Transactional(readOnly = true)
    public RideResponse get(UUID id) {
        return RideMapper.toResponse(require(id));
    }

    /**
     * Plans a new ride: fetches the route from Mapbox and saves the ride as {@code PLANNED}.
     *
     * @param request origin and destination places
     * @return the created ride, without truck or driver
     * @throws ConflictException when origin and destination are identical or Mapbox finds no route (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when {@code MAPBOX_TOKEN} is not configured or
     *     Mapbox fails or is unreachable (HTTP 502)
     */
    @Transactional
    public RideResponse create(RideRequest request) {
        Route route = routeClient.route(request.origin(), request.destination());
        Ride ride = new Ride(
                UUID.randomUUID(),
                request.origin(),
                request.destination(),
                route.points(),
                route.distanceM(),
                route.durationS(),
                clock.instant());
        rideRepository.save(ride);
        return RideMapper.toResponse(ride);
    }

    /**
     * Changes the places of a planned ride, recomputing the route only if a coordinate changed (a label-only
     * edit does not call Mapbox).
     *
     * @param id id of the ride to change
     * @param request new origin and destination
     * @return the updated ride
     * @throws NotFoundException when no ride has that id (HTTP 404)
     * @throws ConflictException when the ride is not planned, or when the route lookup finds no route (HTTP 409)
     * @throws com.livetracking.fleet.common.UpstreamException when a route lookup is needed and
     *     {@code MAPBOX_TOKEN} is missing or Mapbox fails (HTTP 502)
     */
    @Transactional
    public RideResponse update(UUID id, RideRequest request) {
        Ride ride = require(id);
        if (!ride.isPlanned()) {
            throw new ConflictException(ONLY_PLANNED_CAN_CHANGE);
        }
        boolean coordsChanged = Double.compare(ride.getOriginLat(), request.origin().lat()) != 0
                || Double.compare(ride.getOriginLon(), request.origin().lon()) != 0
                || Double.compare(ride.getDestinationLat(), request.destination().lat()) != 0
                || Double.compare(ride.getDestinationLon(), request.destination().lon()) != 0;
        if (coordsChanged) {
            Route route = routeClient.route(request.origin(), request.destination());
            ride.updateRoute(route.points(), route.distanceM(), route.durationS());
        }
        ride.updatePlaces(request.origin(), request.destination());
        rideRepository.save(ride);
        return RideMapper.toResponse(ride);
    }

    /**
     * Assigns a truck and a driver to a planned ride. Busy trucks and drivers are not rejected here; that check
     * happens when the driver starts the ride.
     *
     * @param rideId id of the ride
     * @param request vehicle id and driver id to assign
     * @return the updated ride
     * @throws NotFoundException when the ride, the vehicle or the driver does not exist (HTTP 404)
     * @throws ConflictException when the ride is not planned (HTTP 409)
     */
    @Transactional
    public RideResponse assign(UUID rideId, AssignmentRequest request) {
        Ride ride = require(rideId);
        if (!ride.isPlanned()) {
            throw new ConflictException(ONLY_PLANNED_CAN_CHANGE);
        }
        vehicleService.require(request.vehicleId());
        driverService.require(request.driverId());
        ride.assign(request.vehicleId(), request.driverId());
        rideRepository.save(ride);
        return RideMapper.toResponse(ride);
    }

    /**
     * Deletes a planned ride.
     *
     * @param id id of the ride to delete
     * @throws NotFoundException when no ride has that id (HTTP 404)
     * @throws ConflictException when the ride is not planned (HTTP 409)
     */
    @Transactional
    public void delete(UUID id) {
        Ride ride = require(id);
        if (!ride.isPlanned()) {
            throw new ConflictException(ONLY_PLANNED_CAN_CHANGE);
        }
        rideRepository.delete(ride);
    }

    /**
     * Loads a ride or fails; shared by the other services that need the entity.
     *
     * @param id id of the ride
     * @return the managed ride entity
     * @throws NotFoundException when no ride has that id (HTTP 404)
     */
    public Ride require(UUID id) {
        return rideRepository.findById(id).orElseThrow(() -> new NotFoundException("Ride not found."));
    }
}
