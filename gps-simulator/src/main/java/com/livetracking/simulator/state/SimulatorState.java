package com.livetracking.simulator.state;

import com.livetracking.contracts.common.LatLon;
import com.livetracking.contracts.event.GpsPositionEvent;
import com.livetracking.contracts.event.RideCompletedEvent;
import com.livetracking.contracts.event.RideStartedEvent;
import com.livetracking.contracts.internal.InternalVehicleResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

/** In-memory vehicle positions and active route progress. */
@Component
public class SimulatorState {

    private final ConcurrentMap<UUID, TruckState> trucks = new ConcurrentHashMap<>();
    private final Set<UUID> completedRideIds = ConcurrentHashMap.newKeySet();

    public synchronized void loadFleet(List<InternalVehicleResponse> vehicles) {
        if (vehicles == null) {
            throw new IllegalArgumentException("Fleet response must not be null.");
        }
        vehicles.forEach(vehicle -> addVehicle(vehicle.vehicleId(), vehicle.depotLat(), vehicle.depotLon()));
    }

    public synchronized void addVehicle(UUID vehicleId, double depotLat, double depotLon) {
        if (vehicleId == null) {
            return;
        }
        trucks.putIfAbsent(vehicleId, new TruckState(vehicleId, depotLat, depotLon));
    }

    public synchronized void removeVehicle(UUID vehicleId) {
        if (vehicleId != null) {
            trucks.remove(vehicleId);
        }
    }

    /** Returns false for unknown trucks, invalid routes, completed rides, or a conflicting active ride. */
    public synchronized boolean startRide(RideStartedEvent event) {
        if (event == null || event.rideId() == null || event.vehicleId() == null) {
            return false;
        }
        if (completedRideIds.contains(event.rideId())) {
            return false;
        }
        TruckState truck = trucks.get(event.vehicleId());
        if (truck == null || event.route() == null || event.route().isEmpty()) {
            return false;
        }
        if (truck.ride != null) {
            return truck.ride.rideId.equals(event.rideId());
        }
        // A redelivery can arrive after this same ride completed. Check all trucks too, since a
        // duplicate should not start a second copy if the truck id in the delivery is stale.
        if (trucks.values().stream().anyMatch(candidate -> candidate.ride != null
                && candidate.ride.rideId.equals(event.rideId()))) {
            return false;
        }
        List<LatLon> route;
        try {
            route = List.copyOf(event.route());
        } catch (NullPointerException exception) {
            return false;
        }
        if (route.stream().anyMatch(point -> point == null
                || !Double.isFinite(point.lat()) || !Double.isFinite(point.lon()))) {
            return false;
        }
        truck.ride = new MovingRide(
                event.rideId(), event.driverUserId(), route,
                Double.isFinite(event.distanceM()) ? Math.max(0, event.distanceM()) : 0,
                event.durationS());
        return true;
    }

    public synchronized List<TickResult> advance(Duration tick, double speedFactor, Instant recordedAt) {
        double wallSeconds = tick.toNanos() / 1_000_000_000d;
        List<TickResult> results = new ArrayList<>(trucks.size());
        for (TruckState truck : trucks.values()) {
            MovingRide ride = truck.ride;
            if (ride == null) {
                results.add(new TickResult(new GpsPositionEvent(
                        truck.vehicleId, null, null, truck.parkedLat, truck.parkedLon,
                        truck.lastHeading, 0, recordedAt), null));
                continue;
            }

            ride.elapsedSeconds += Math.max(0, wallSeconds) * speedFactor;
            double routeLength = routeLength(ride.route);
            boolean arrived = ride.route.size() == 1 || routeLength == 0
                    || ride.durationSeconds <= 0 || !Double.isFinite(ride.durationSeconds)
                    || ride.elapsedSeconds >= ride.durationSeconds;
            RoutePosition position = arrived
                    ? routePosition(ride.route, routeLength, routeLength)
                    : routePosition(ride.route, routeLength,
                            routeLength * clamp(ride.elapsedSeconds / ride.durationSeconds));
            truck.lastHeading = position.heading;

            double speedKmh = ride.durationSeconds > 0 && Double.isFinite(ride.durationSeconds)
                    ? ride.distanceM / ride.durationSeconds * 3.6 * speedFactor
                    : 0;
            GpsPositionEvent gps = new GpsPositionEvent(
                    truck.vehicleId, ride.rideId, ride.driverUserId,
                    position.lat, position.lon, position.heading,
                    arrived ? 0 : Math.max(0, speedKmh), recordedAt);
            RideCompletedEvent completion = null;
            if (arrived) {
                truck.parkedLat = position.lat;
                truck.parkedLon = position.lon;
                truck.ride = null;
                completedRideIds.add(ride.rideId);
                completion = new RideCompletedEvent(ride.rideId);
            }
            results.add(new TickResult(gps, completion));
        }
        return List.copyOf(results);
    }

    public int vehicleCount() {
        return trucks.size();
    }

    public synchronized boolean isOnRide(UUID vehicleId) {
        TruckState truck = trucks.get(vehicleId);
        return truck != null && truck.ride != null;
    }

    private static double routeLength(List<LatLon> route) {
        double total = 0;
        for (int i = 1; i < route.size(); i++) {
            total += distanceMeters(route.get(i - 1), route.get(i));
        }
        return total;
    }

    private static RoutePosition routePosition(List<LatLon> route, double totalLength, double targetLength) {
        if (route.size() == 1 || totalLength == 0) {
            LatLon last = route.get(route.size() - 1);
            return new RoutePosition(last.lat(), last.lon(), 0);
        }
        double travelled = 0;
        double lastHeading = 0;
        for (int i = 1; i < route.size(); i++) {
            LatLon start = route.get(i - 1);
            LatLon end = route.get(i);
            double segmentLength = distanceMeters(start, end);
            if (segmentLength == 0) {
                continue;
            }
            lastHeading = bearing(start, end);
            if (targetLength <= travelled + segmentLength) {
                double fraction = clamp((targetLength - travelled) / segmentLength);
                return new RoutePosition(
                        start.lat() + (end.lat() - start.lat()) * fraction,
                        start.lon() + (end.lon() - start.lon()) * fraction,
                        lastHeading);
            }
            travelled += segmentLength;
        }
        LatLon last = route.get(route.size() - 1);
        return new RoutePosition(last.lat(), last.lon(), lastHeading);
    }

    private static double distanceMeters(LatLon a, LatLon b) {
        double lat1 = Math.toRadians(a.lat());
        double lat2 = Math.toRadians(b.lat());
        double deltaLat = lat2 - lat1;
        double deltaLon = Math.toRadians(b.lon() - a.lon());
        double h = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(deltaLon / 2), 2);
        return 6_371_000 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
    }

    private static double bearing(LatLon from, LatLon to) {
        double lat1 = Math.toRadians(from.lat());
        double lat2 = Math.toRadians(to.lat());
        double deltaLon = Math.toRadians(to.lon() - from.lon());
        double y = Math.sin(deltaLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(deltaLon);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    public record TickResult(GpsPositionEvent position, RideCompletedEvent completion) {}

    private static final class TruckState {
        private final UUID vehicleId;
        private double parkedLat;
        private double parkedLon;
        private double lastHeading;
        private MovingRide ride;

        private TruckState(UUID vehicleId, double parkedLat, double parkedLon) {
            this.vehicleId = vehicleId;
            this.parkedLat = parkedLat;
            this.parkedLon = parkedLon;
        }
    }

    private static final class MovingRide {
        private final UUID rideId;
        private final UUID driverUserId;
        private final List<LatLon> route;
        private final double distanceM;
        private final double durationSeconds;
        private double elapsedSeconds;

        private MovingRide(UUID rideId, UUID driverUserId, List<LatLon> route, double distanceM, double durationSeconds) {
            this.rideId = rideId;
            this.driverUserId = driverUserId;
            this.route = route;
            this.distanceM = distanceM;
            this.durationSeconds = durationSeconds;
        }
    }

    private record RoutePosition(double lat, double lon, double heading) {}
}
