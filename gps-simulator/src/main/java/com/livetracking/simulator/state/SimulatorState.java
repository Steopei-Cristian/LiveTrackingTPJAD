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

/**
 * The simulator's whole world, held in memory (there is no database): every known vehicle with its parked or
 * current position, and the route progress of the ride it is driving, if any. It is filled by {@code FleetBootstrap}
 * at startup, changed by {@code SimulatorEventListener} when RabbitMQ delivers vehicle and ride events, and advanced
 * by {@code GpsPositionScheduler} once per tick. State is lost on restart, which is why the restart is announced
 * with a {@code simulator.started} event. Mutating methods are {@code synchronized} because the RabbitMQ listener
 * threads and the scheduler thread share this object.
 */
@Component
public class SimulatorState {

    /** All vehicles by id; a vehicle exists here from creation until deletion. */
    private final ConcurrentMap<UUID, TruckState> trucks = new ConcurrentHashMap<>();
    /** Rides that already finished, kept so a redelivered {@code ride.started} event cannot restart them. */
    private final Set<UUID> completedRideIds = ConcurrentHashMap.newKeySet();

    /**
     * Creates an empty state; vehicles are added by {@link #loadFleet(List)} and {@link #addVehicle}.
     */
    public SimulatorState() {
    }

    /**
     * Registers every vehicle returned by fleet-service, each parked at its depot; already known vehicles are kept.
     *
     * @param vehicles the fleet from fleet-service; not {@code null}, may be empty
     * @throws IllegalArgumentException if {@code vehicles} is {@code null}
     */
    public synchronized void loadFleet(List<InternalVehicleResponse> vehicles) {
        if (vehicles == null) {
            throw new IllegalArgumentException("Fleet response must not be null.");
        }
        vehicles.forEach(vehicle -> addVehicle(vehicle.vehicleId(), vehicle.depotLat(), vehicle.depotLon()));
    }

    /**
     * Adds a vehicle parked at its depot; does nothing if the id is already known, so a redelivered event is safe.
     *
     * @param vehicleId identifier of the vehicle; a {@code null} id is ignored
     * @param depotLat  depot latitude in degrees, -90..90; the vehicle's initial parked position
     * @param depotLon  depot longitude in degrees, -180..180; the vehicle's initial parked position
     */
    public synchronized void addVehicle(UUID vehicleId, double depotLat, double depotLon) {
        if (vehicleId == null) {
            return;
        }
        trucks.putIfAbsent(vehicleId, new TruckState(vehicleId, depotLat, depotLon));
    }

    /**
     * Removes a vehicle; a ride it was driving disappears with it and is never reported as completed.
     *
     * @param vehicleId identifier of the vehicle; a {@code null} or unknown id is ignored
     */
    public synchronized void removeVehicle(UUID vehicleId) {
        if (vehicleId != null) {
            trucks.remove(vehicleId);
        }
    }

    /**
     * Gives a parked vehicle the route of a new ride. The event is refused (returns {@code false}) when it is
     * unusable or would conflict with the current state; a redelivery of the ride already being driven counts as
     * accepted.
     *
     * @param event the ride-started event; must carry a ride id, a known vehicle id and a non-empty route of
     *              finite coordinates; {@code distanceM} and {@code durationS} set the speed
     * @return {@code true} if the ride is now (or already was) being driven; {@code false} for a {@code null} or
     *         incomplete event, an unknown vehicle, an empty or invalid route, a ride that already completed, a
     *         vehicle busy with another ride, or a ride already running on another vehicle
     */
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

    /**
     * Moves every vehicle forward by one tick and reports where each one is now. Idle vehicles report their parked
     * position with speed 0. A vehicle on a ride moves along its route; the tick on which it arrives reports the
     * final point with speed 0, parks the vehicle there and returns a completion event for the ride.
     *
     * @param tick        wall-clock length of the tick; not {@code null}
     * @param speedFactor how many simulated seconds pass per wall-clock second (positive, finite); a value above 1
     *                    makes rides finish faster than their real route duration
     * @param recordedAt  timestamp put on every position of this tick; not {@code null}
     * @return one result per vehicle, as an immutable list; the completion is {@code null} unless the ride ended
     *         on this tick
     */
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

            // Progress is time-based: elapsed simulated time divided by the ride's duration gives the fraction of the
            // route covered, so the truck always finishes after durationSeconds / speedFactor of wall-clock time
            // regardless of the tick length.
            ride.elapsedSeconds += Math.max(0, wallSeconds) * speedFactor;
            double routeLength = routeLength(ride.route);
            // Arrival also covers degenerate rides (one point, zero length, no usable duration) so they complete
            // on their first tick instead of hanging forever.
            boolean arrived = ride.route.size() == 1 || routeLength == 0
                    || ride.durationSeconds <= 0 || !Double.isFinite(ride.durationSeconds)
                    || ride.elapsedSeconds >= ride.durationSeconds;
            RoutePosition position = arrived
                    ? routePosition(ride.route, routeLength, routeLength)
                    : routePosition(ride.route, routeLength,
                            routeLength * clamp(ride.elapsedSeconds / ride.durationSeconds));
            truck.lastHeading = position.heading;

            // Average speed of the whole ride (distance / duration, m/s to km/h), multiplied by the speed factor so the
            // reported figure matches how fast the truck really moves on the map.
            double speedKmh = ride.durationSeconds > 0 && Double.isFinite(ride.durationSeconds)
                    ? ride.distanceM / ride.durationSeconds * 3.6 * speedFactor
                    : 0;
            GpsPositionEvent gps = new GpsPositionEvent(
                    truck.vehicleId, ride.rideId, ride.driverUserId,
                    position.lat, position.lon, position.heading,
                    arrived ? 0 : Math.max(0, speedKmh), recordedAt);
            RideCompletedEvent completion = null;
            if (arrived) {
                // Park the truck where the ride ended and remember the ride id, so the completion is reported
                // exactly once and a redelivered ride.started cannot restart it.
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

    /**
     * Counts the vehicles currently known to the simulator.
     *
     * @return the number of vehicles, zero or more
     */
    public int vehicleCount() {
        return trucks.size();
    }

    /**
     * Tells whether a vehicle is currently driving a ride.
     *
     * @param vehicleId identifier of the vehicle; must not be {@code null}
     * @return {@code true} if the vehicle exists and has an active ride; {@code false} if it is parked or unknown
     */
    public synchronized boolean isOnRide(UUID vehicleId) {
        TruckState truck = trucks.get(vehicleId);
        return truck != null && truck.ride != null;
    }

    /**
     * Sums the lengths of the route's segments.
     *
     * @param route the route points in driving order; not {@code null}
     * @return the length in metres; zero for a route of fewer than two points
     */
    private static double routeLength(List<LatLon> route) {
        double total = 0;
        for (int i = 1; i < route.size(); i++) {
            total += distanceMeters(route.get(i - 1), route.get(i));
        }
        return total;
    }

    /**
     * Finds the point lying a given distance along the route, and the direction of travel there.
     *
     * @param route        the route points in driving order; not {@code null}, not empty
     * @param totalLength  length of the whole route in metres, as computed by {@link #routeLength}
     * @param targetLength distance from the start in metres; values past {@code totalLength} yield the last point
     * @return the interpolated position and the heading of the segment it lies on
     */
    private static RoutePosition routePosition(List<LatLon> route, double totalLength, double targetLength) {
        if (route.size() == 1 || totalLength == 0) {
            LatLon last = route.get(route.size() - 1);
            return new RoutePosition(last.lat(), last.lon(), 0);
        }
        double travelled = 0;
        double lastHeading = 0;
        // Walk the polyline segment by segment, accumulating haversine lengths, until the segment that contains the
        // target distance is found; then place the truck on it. Zero-length segments are skipped because they would
        // divide by zero below and have no direction.
        for (int i = 1; i < route.size(); i++) {
            LatLon start = route.get(i - 1);
            LatLon end = route.get(i);
            double segmentLength = distanceMeters(start, end);
            if (segmentLength == 0) {
                continue;
            }
            lastHeading = bearing(start, end);
            if (targetLength <= travelled + segmentLength) {
                // Linear interpolation of the coordinates inside the segment; route segments from the routing
                // service are short enough that the difference from a great-circle path is negligible.
                double fraction = clamp((targetLength - travelled) / segmentLength);
                return new RoutePosition(
                        start.lat() + (end.lat() - start.lat()) * fraction,
                        start.lon() + (end.lon() - start.lon()) * fraction,
                        lastHeading);
            }
            travelled += segmentLength;
        }
        // The target is beyond the end (floating-point rounding): stay on the last point, keep the last heading.
        LatLon last = route.get(route.size() - 1);
        return new RoutePosition(last.lat(), last.lon(), lastHeading);
    }

    /**
     * Computes the great-circle distance between two points with the haversine formula.
     *
     * @param a first point; not {@code null}
     * @param b second point; not {@code null}
     * @return the distance in metres on a sphere of Earth's mean radius (6,371 km)
     */
    private static double distanceMeters(LatLon a, LatLon b) {
        double lat1 = Math.toRadians(a.lat());
        double lat2 = Math.toRadians(b.lat());
        double deltaLat = lat2 - lat1;
        double deltaLon = Math.toRadians(b.lon() - a.lon());
        // Haversine: h is the squared half-chord between the points; 2R * atan2(sqrt(h), sqrt(1-h)) turns it into an
        // arc length and stays accurate for the very short distances between consecutive route points.
        double h = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(deltaLon / 2), 2);
        return 6_371_000 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
    }

    /**
     * Computes the initial compass bearing from one point to another.
     *
     * @param from start point; not {@code null}
     * @param to   end point; not {@code null}
     * @return the bearing in degrees clockwise from north, in the range 0 (inclusive) to 360 (exclusive)
     */
    private static double bearing(LatLon from, LatLon to) {
        double lat1 = Math.toRadians(from.lat());
        double lat2 = Math.toRadians(to.lat());
        double deltaLon = Math.toRadians(to.lon() - from.lon());
        double y = Math.sin(deltaLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2) * Math.cos(deltaLon);
        // atan2 gives -180..180; shifting by 360 and taking the remainder maps it to the compass range 0..360.
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    /**
     * Restricts a value to the range 0..1.
     *
     * @param value any number
     * @return 0 if {@code value} is below 0, 1 if above 1, otherwise {@code value}
     */
    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    /**
     * What one vehicle produced during one tick.
     *
     * @param position   the vehicle's GPS fix for this tick; never {@code null}; its ride id and driver are
     *                   {@code null} while the vehicle is idle
     * @param completion the ride-completed event if the vehicle arrived on this tick, otherwise {@code null}
     */
    public record TickResult(GpsPositionEvent position, RideCompletedEvent completion) {}

    /** Mutable state of one vehicle; only accessed while holding the lock of the enclosing state. */
    private static final class TruckState {
        /** Identifier of the vehicle. */
        private final UUID vehicleId;
        /** Latitude where the vehicle is parked (depot, or the end of its last ride), in degrees. */
        private double parkedLat;
        /** Longitude where the vehicle is parked, in degrees. */
        private double parkedLon;
        /** Last heading in degrees, reported while parked so the marker keeps pointing the way it arrived. */
        private double lastHeading;
        /** The ride being driven, or {@code null} while parked. */
        private MovingRide ride;

        /**
         * Creates a parked vehicle.
         *
         * @param vehicleId  identifier of the vehicle; not {@code null}
         * @param parkedLat  initial latitude in degrees
         * @param parkedLon  initial longitude in degrees
         */
        private TruckState(UUID vehicleId, double parkedLat, double parkedLon) {
            this.vehicleId = vehicleId;
            this.parkedLat = parkedLat;
            this.parkedLon = parkedLon;
        }
    }

    /** Progress of one ride along its route; only accessed while holding the lock of the enclosing state. */
    private static final class MovingRide {
        /** Identifier of the ride. */
        private final UUID rideId;
        /** User id of the driver, copied onto every position so tracking can route it to the driver's topic. */
        private final UUID driverUserId;
        /** Route points in driving order; an immutable copy. */
        private final List<LatLon> route;
        /** Route length announced by the routing service, in metres; used for the reported speed. */
        private final double distanceM;
        /** Route duration announced by the routing service, in seconds, before the speed factor is applied. */
        private final double durationSeconds;
        /** Simulated seconds travelled so far (wall-clock time multiplied by the speed factor). */
        private double elapsedSeconds;

        /**
         * Creates a ride that has not moved yet.
         *
         * @param rideId       identifier of the ride; not {@code null}
         * @param driverUserId user id of the driver; may be {@code null}
         * @param route        route points in driving order; not {@code null}, not empty, finite coordinates
         * @param distanceM    route length in metres, zero or more
         * @param durationSeconds route duration in seconds; a value that is not positive makes the ride finish on its
         *                     first tick
         */
        private MovingRide(UUID rideId, UUID driverUserId, List<LatLon> route, double distanceM, double durationSeconds) {
            this.rideId = rideId;
            this.driverUserId = driverUserId;
            this.route = route;
            this.distanceM = distanceM;
            this.durationSeconds = durationSeconds;
        }
    }

    /**
     * A point on the route with the direction of travel there.
     *
     * @param lat     latitude in degrees
     * @param lon     longitude in degrees
     * @param heading compass bearing in degrees, 0 (inclusive) to 360 (exclusive)
     */
    private record RoutePosition(double lat, double lon, double heading) {}
}
