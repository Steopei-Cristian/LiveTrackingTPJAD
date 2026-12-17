package com.livetracking.fleet.stats;

import com.livetracking.contracts.api.fleet.StatsResponse;
import com.livetracking.contracts.api.fleet.StatsResponse.DayStats;
import com.livetracking.contracts.api.fleet.StatsResponse.DistanceTotals;
import com.livetracking.contracts.api.fleet.StatsResponse.DriverStats;
import com.livetracking.contracts.api.fleet.StatsResponse.RideCounts;
import com.livetracking.contracts.api.fleet.StatsResponse.TruckStats;
import com.livetracking.contracts.common.RideStatus;
import com.livetracking.fleet.common.BadRequestException;
import com.livetracking.fleet.common.ForbiddenException;
import com.livetracking.fleet.common.NotFoundException;
import com.livetracking.fleet.common.UpstreamException;
import com.livetracking.fleet.driver.Driver;
import com.livetracking.fleet.driver.DriverRepository;
import com.livetracking.fleet.ride.Ride;
import com.livetracking.fleet.ride.RideRepository;
import com.livetracking.fleet.tracking.TrackingClient;
import com.livetracking.fleet.vehicle.Vehicle;
import com.livetracking.fleet.vehicle.VehicleRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes ride and distance statistics over completed rides in {@code fleet_db}.
 *
 * <p>A period is a range of calendar days in the Europe/Bucharest time zone, both ends inclusive. Distances are
 * measured from the recorded GPS points through tracking-service; when that is unavailable the planned route
 * distance is used instead. Used by {@link StatsController}: the fleet-wide view is for the {@code DISPATCHER}
 * role, the personal view for the {@code DRIVER} role.
 */
@Service
public class StatsService {

    /** Time zone that defines where a "day" starts and ends for every statistic. */
    static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    /** Source of completed rides and ride counts. */
    private final RideRepository rideRepository;

    /** Source of driver names and of the user-to-driver mapping. */
    private final DriverRepository driverRepository;

    /** Source of plates for the per-truck table. */
    private final VehicleRepository vehicleRepository;

    /** Client of tracking-service that measures the distance actually driven. */
    private final TrackingClient trackingClient;

    /** Time source that defines "today". */
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param rideRepository ride persistence; must not be null
     * @param driverRepository driver persistence; must not be null
     * @param vehicleRepository vehicle persistence; must not be null
     * @param trackingClient tracking-service client; must not be null
     * @param clock time source; must not be null
     */
    public StatsService(
            RideRepository rideRepository,
            DriverRepository driverRepository,
            VehicleRepository vehicleRepository,
            TrackingClient trackingClient,
            Clock clock) {
        this.rideRepository = rideRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
        this.trackingClient = trackingClient;
        this.clock = clock;
    }

    /**
     * Statistics for the whole fleet, or for one driver.
     *
     * @param from first day of the period (inclusive), or null for the day of the first completed ride
     * @param to last day of the period (inclusive), or null for today
     * @param driverId driver to restrict to, or null for the whole fleet; the per-truck and per-driver tables are
     *     filled only when it is null
     * @return the statistics for the period
     * @throws NotFoundException when {@code driverId} is given and no such driver exists (HTTP 404)
     * @throws BadRequestException when both dates are given and {@code from} is after {@code to} (HTTP 400)
     */
    @Transactional(readOnly = true)
    public StatsResponse fleetStats(LocalDate from, LocalDate to, UUID driverId) {
        if (driverId != null && driverRepository.findById(driverId).isEmpty()) {
            throw new NotFoundException("Driver not found.");
        }
        return compute(from, to, driverId, driverId == null);
    }

    /**
     * Statistics for the logged-in driver.
     *
     * @param userId auth-service user id of the driver (the JWT subject)
     * @param from first day of the period (inclusive), or null for the driver's first completed ride
     * @param to last day of the period (inclusive), or null for today
     * @return the driver's statistics, without per-truck and per-driver tables
     * @throws ForbiddenException when the user has no driver profile (HTTP 403)
     * @throws BadRequestException when both dates are given and {@code from} is after {@code to} (HTTP 400)
     */
    @Transactional(readOnly = true)
    public StatsResponse driverStats(UUID userId, LocalDate from, LocalDate to) {
        Driver driver = driverRepository
                .findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("This account is not a driver."));
        return compute(from, to, driver.getId(), false);
    }

    /**
     * Builds the statistics for a period; shared by the fleet and driver views.
     *
     * @param from first day of the period (inclusive), or null for the first completed ride's day
     * @param to last day of the period (inclusive), or null for today
     * @param driverId driver to restrict to, or null for all drivers
     * @param breakdowns whether to fill the per-truck and per-driver tables
     * @return the statistics; {@code distanceMeasured} is false when tracking-service could not be reached and
     *     planned distances were used
     * @throws BadRequestException when both dates are given and {@code from} is after {@code to}
     */
    private StatsResponse compute(LocalDate from, LocalDate to, UUID driverId, boolean breakdowns) {
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("The start date must be on or before the end date.");
        }
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : firstCompletedDate(driverId, end);

        // The window is [from 00:00, day after "to" 00:00) in Europe/Bucharest: inclusive start, exclusive end, so a
        // ride completed exactly at midnight belongs to the new day and the last day is counted in full.
        Instant windowStart = start.atStartOfDay(ZONE).toInstant();
        Instant windowEnd = end.plusDays(1).atStartOfDay(ZONE).toInstant();
        List<Ride> rides = driverId == null
                ? rideRepository.findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        RideStatus.COMPLETED, windowStart, windowEnd)
                : rideRepository.findByStatusAndDriverIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        RideStatus.COMPLETED, driverId, windowStart, windowEnd);

        // Distance fallback: use the GPS-measured distance. If tracking-service is down the whole report falls back
        // to planned route distances and is flagged distanceMeasured=false; a single ride with too few GPS points
        // falls back to its planned distance silently (see getOrDefault below).
        boolean measured = true;
        Map<UUID, Double> driven = Map.of();
        if (!rides.isEmpty()) {
            try {
                driven = trackingClient.drivenDistances(
                        rides.stream().map(Ride::getId).toList());
            } catch (UpstreamException ex) {
                measured = false;
            }
        }

        Map<LocalDate, long[]> perDayCount = new LinkedHashMap<>();
        Map<LocalDate, double[]> perDayMetres = new HashMap<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            perDayCount.put(day, new long[1]);
            perDayMetres.put(day, new double[1]);
        }

        double totalM = 0;
        Map<UUID, Totals> perVehicle = new HashMap<>();
        Map<UUID, Totals> perDriver = new HashMap<>();
        for (Ride ride : rides) {
            double metres = driven.getOrDefault(ride.getId(), ride.getDistanceM());
            totalM += metres;
            LocalDate day = ride.getCompletedAt().atZone(ZONE).toLocalDate();
            long[] count = perDayCount.get(day);
            if (count != null) {
                count[0]++;
                perDayMetres.get(day)[0] += metres;
            }
            if (breakdowns) {
                if (ride.getVehicleId() != null) {
                    perVehicle.computeIfAbsent(ride.getVehicleId(), id -> new Totals()).add(metres);
                }
                if (ride.getDriverId() != null) {
                    perDriver.computeIfAbsent(ride.getDriverId(), id -> new Totals()).add(metres);
                }
            }
        }

        long completed = rides.size();
        double totalKm = totalM / 1000.0;
        double averageKm = completed == 0 ? 0 : totalKm / completed;

        List<DayStats> perDayStats = new ArrayList<>();
        perDayCount.forEach((day, count) ->
                perDayStats.add(new DayStats(day, count[0], roundKm(perDayMetres.get(day)[0] / 1000.0))));

        List<TruckStats> perTruck = breakdowns ? truckStats(perVehicle) : List.of();
        List<DriverStats> perDriverStats = breakdowns ? driverStats(perDriver) : List.of();

        RideCounts counts = new RideCounts(
                completed,
                count(RideStatus.IN_PROGRESS, driverId),
                count(RideStatus.PLANNED, driverId));
        return new StatsResponse(
                start,
                end,
                counts,
                new DistanceTotals(roundKm(totalKm), roundKm(averageKm)),
                measured,
                perDayStats,
                perTruck,
                perDriverStats);
    }

    /**
     * Finds the default start of a period: the day of the earliest completed ride.
     *
     * @param driverId driver to restrict to, or null for all drivers
     * @param end last day of the period, used when there is no completed ride or the first one is later than it
     * @return the day of the first completed ride in Europe/Bucharest, but never after {@code end}
     */
    private LocalDate firstCompletedDate(UUID driverId, LocalDate end) {
        var first = driverId == null
                ? rideRepository.findFirstByStatusOrderByCompletedAtAsc(RideStatus.COMPLETED)
                : rideRepository.findFirstByStatusAndDriverIdOrderByCompletedAtAsc(RideStatus.COMPLETED, driverId);
        LocalDate start = first.map(ride -> ride.getCompletedAt().atZone(ZONE).toLocalDate())
                .orElse(end);
        return start.isAfter(end) ? end : start;
    }

    /**
     * Counts rides currently in a status, for the whole fleet or one driver.
     *
     * @param status status to count
     * @param driverId driver to restrict to, or null for all drivers
     * @return number of matching rides, regardless of the period
     */
    private long count(RideStatus status, UUID driverId) {
        return driverId == null
                ? rideRepository.countByStatus(status)
                : rideRepository.countByStatusAndDriverId(status, driverId);
    }

    /**
     * Builds the per-truck table.
     *
     * @param perVehicle ride count and metres per vehicle id
     * @return one row per still-existing vehicle, most kilometres first, then by plate; empty when no rides
     */
    private List<TruckStats> truckStats(Map<UUID, Totals> perVehicle) {
        if (perVehicle.isEmpty()) {
            return List.of();
        }
        Map<UUID, Vehicle> vehicles = new HashMap<>();
        vehicleRepository.findAllById(perVehicle.keySet()).forEach(v -> vehicles.put(v.getId(), v));
        return perVehicle.entrySet().stream()
                .filter(entry -> vehicles.containsKey(entry.getKey()))
                .sorted(byKmDescending(Map.Entry::getValue, entry -> vehicles.get(entry.getKey()).getPlate()))
                .map(entry -> new TruckStats(
                        entry.getKey(),
                        vehicles.get(entry.getKey()).getPlate(),
                        entry.getValue().rides,
                        roundKm(entry.getValue().metres / 1000.0)))
                .toList();
    }

    /**
     * Builds the per-driver table.
     *
     * @param perDriver ride count and metres per driver id
     * @return one row per still-existing driver, most kilometres first, then by name; empty when no rides
     */
    private List<DriverStats> driverStats(Map<UUID, Totals> perDriver) {
        if (perDriver.isEmpty()) {
            return List.of();
        }
        Map<UUID, Driver> drivers = new HashMap<>();
        driverRepository.findAllById(perDriver.keySet()).forEach(d -> drivers.put(d.getId(), d));
        return perDriver.entrySet().stream()
                .filter(entry -> drivers.containsKey(entry.getKey()))
                .sorted(byKmDescending(Map.Entry::getValue, entry -> drivers.get(entry.getKey()).getName()))
                .map(entry -> new DriverStats(
                        entry.getKey(),
                        drivers.get(entry.getKey()).getName(),
                        entry.getValue().rides,
                        roundKm(entry.getValue().metres / 1000.0)))
                .toList();
    }

    /**
     * Builds a comparator that sorts by distance, largest first, and breaks ties alphabetically.
     *
     * @param totals extracts the distance totals from an item
     * @param label extracts the tie-break text (plate or name) from an item
     * @param <T> the item type being sorted
     * @return the comparator
     */
    private static <T> Comparator<T> byKmDescending(
            java.util.function.Function<T, Totals> totals, java.util.function.Function<T, String> label) {
        return Comparator.<T>comparingDouble(item -> totals.apply(item).metres)
                .reversed()
                .thenComparing(label);
    }

    /**
     * Rounds a distance to one decimal place for display.
     *
     * @param km distance in kilometres
     * @return the distance rounded to 0.1 km
     */
    private static double roundKm(double km) {
        return Math.round(km * 10) / 10.0;
    }

    /** Running ride count and distance for one truck or driver. */
    private static final class Totals {
        /** Number of rides added so far. */
        private long rides;

        /** Sum of the distances added so far, in metres. */
        private double metres;

        /** Creates empty totals. */
        Totals() {}

        /**
         * Adds one ride.
         *
         * @param m distance of the ride in metres
         */
        void add(double m) {
            rides++;
            metres += m;
        }
    }
}
