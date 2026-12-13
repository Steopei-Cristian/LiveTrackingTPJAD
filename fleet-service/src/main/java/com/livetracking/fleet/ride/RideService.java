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

@Service
public class RideService {

    private static final String ONLY_PLANNED_CAN_CHANGE = "Only a planned ride can be changed.";

    private final RideRepository rideRepository;
    private final RouteClient routeClient;
    private final VehicleService vehicleService;
    private final DriverService driverService;
    private final Clock clock;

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

    @Transactional(readOnly = true)
    public List<RideResponse> list(RideStatus statusOrNull) {
        List<Ride> rides = statusOrNull == null
                ? rideRepository.findAllByOrderByCreatedAtDesc()
                : rideRepository.findByStatusOrderByCreatedAtDesc(statusOrNull);
        return rides.stream().map(RideMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RideResponse get(UUID id) {
        return RideMapper.toResponse(require(id));
    }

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

    @Transactional
    public void delete(UUID id) {
        Ride ride = require(id);
        if (!ride.isPlanned()) {
            throw new ConflictException(ONLY_PLANNED_CAN_CHANGE);
        }
        rideRepository.delete(ride);
    }

    public Ride require(UUID id) {
        return rideRepository.findById(id).orElseThrow(() -> new NotFoundException("Ride not found."));
    }
}
