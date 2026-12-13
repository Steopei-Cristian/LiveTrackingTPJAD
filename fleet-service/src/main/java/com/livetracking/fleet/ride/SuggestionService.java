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

/** Suggests free trucks for a ride, nearest to its origin first. */
@Service
public class SuggestionService {

    private final RideService rideService;
    private final VehicleRepository vehicleRepository;
    private final Availability availability;
    private final TrackingClient trackingClient;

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

    public List<SuggestedVehicleResponse> suggest(UUID rideId) {
        Ride ride = rideService.require(rideId);
        Set<UUID> busy = availability.busyVehicleIds();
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
        for (NearestVehicleResponse n : nearest) {
            Vehicle vehicle = free.remove(n.vehicleId());
            if (vehicle != null) {
                result.add(toResponse(vehicle, n.distanceM()));
            }
        }
        free.values().forEach(v -> result.add(toResponse(v, null)));
        return result;
    }

    private static SuggestedVehicleResponse toResponse(Vehicle vehicle, Double distanceM) {
        return new SuggestedVehicleResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getModel(), distanceM);
    }
}
