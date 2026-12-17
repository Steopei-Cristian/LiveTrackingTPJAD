package com.livetracking.fleet.ride;

import com.livetracking.contracts.api.fleet.SuggestedVehicleResponse;
import com.livetracking.contracts.internal.NearestVehicleResponse;
import com.livetracking.fleet.availability.Availability;
import com.livetracking.fleet.tracking.TrackingClient;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Suggests free trucks for a ride, nearest to its origin first.
 *
 * <p>Combines the free vehicles in {@code fleet_db} with distances computed by tracking-service from the trucks'
 * last known GPS positions. Used by {@link RideSuggestionController}, which only the {@code DISPATCHER} role may
 * call.
 */
@Service
public class SuggestionService {

    /** Used to load the ride whose origin is the reference point. */
    private final RideService rideService;

    /** Source of all vehicles. */
    private final VehicleRepository vehicleRepository;

    /** Tells which vehicles are busy and must not be suggested. */
    private final Availability availability;

    /** Client of tracking-service that orders trucks by distance. */
    private final TrackingClient trackingClient;

    /**
     * Creates the service.
     *
     * @param rideService ride lookup; must not be null
     * @param vehicleRepository vehicle persistence; must not be null
     * @param availability busy vehicle lookup; must not be null
     * @param trackingClient tracking-service client; must not be null
     */
    public SuggestionService(
            RideService rideService,
            VehicleRepository vehicleRepository,
            Availability availability,
            TrackingClient trackingClient) {
        this.rideService = rideService;
        this.vehicleRepository = vehicleRepository;
        this.availability = availability;
        this.trackingClient = trackingClient;
    }

    /**
     * Lists the free trucks for a ride, ordered by distance from the ride's origin.
     *
     * @param rideId id of the ride to find trucks for
     * @return free trucks nearest first, each with its distance in metres; trucks whose position is unknown come
     *     last, ordered by plate, with a null distance; empty when every truck is busy
     * @throws com.livetracking.fleet.common.NotFoundException when no ride has that id (HTTP 404)
     * @throws com.livetracking.fleet.common.UpstreamException when tracking-service fails or is unreachable
     *     (HTTP 502)
     */
    public List<SuggestedVehicleResponse> suggest(UUID rideId) {
        Ride ride = rideService.require(rideId);
        Set<UUID> busy = availability.busyVehicleIds();
        // Free trucks keyed by id, kept in plate order: it is the order of the trailing "unknown position" group.
        Map<UUID, Vehicle> free = new LinkedHashMap<>();
        vehicleRepository.findAll().stream()
                .filter(v -> !busy.contains(v.getId()))
                .sorted(Comparator.comparing(Vehicle::getPlate))
                .forEach(v -> free.put(v.getId(), v));
        if (free.isEmpty()) {
            return List.of();
        }

        List<NearestVehicleResponse> nearest =
                trackingClient.nearest(ride.getOriginLat(), ride.getOriginLon(), List.copyOf(free.keySet()));

        List<SuggestedVehicleResponse> result = new ArrayList<>(free.size());
        // Tracking already sorted these by distance; keep its order and remove each truck from the pool.
        for (NearestVehicleResponse n : nearest) {
            Vehicle vehicle = free.remove(n.vehicleId());
            if (vehicle != null) {
                result.add(toResponse(vehicle, n.distanceM()));
            }
        }
        // Whatever tracking did not return has no known position: list it last, in plate order, without distance.
        free.values().forEach(v -> result.add(toResponse(v, null)));
        return result;
    }

    /**
     * Maps a vehicle and a distance to the API representation.
     *
     * @param vehicle the suggested truck
     * @param distanceM distance to the ride origin in metres, or null when the truck has no known position
     * @return the response record
     */
    private static SuggestedVehicleResponse toResponse(Vehicle vehicle, Double distanceM) {
        return new SuggestedVehicleResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getModel(), distanceM);
    }
}
