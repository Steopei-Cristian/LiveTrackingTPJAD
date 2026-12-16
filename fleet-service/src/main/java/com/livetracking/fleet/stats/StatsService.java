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

@Service
public class StatsService {

    static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    private final RideRepository rideRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;
    private final TrackingClient trackingClient;
    private final Clock clock;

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

    /** Whole fleet when driverId is null (with per-truck and per-driver tables), otherwise one driver. */
    @Transactional(readOnly = true)
    public StatsResponse fleetStats(LocalDate from, LocalDate to, UUID driverId) {
        if (driverId != null && driverRepository.findById(driverId).isEmpty()) {
            throw new NotFoundException("Driver not found.");
        }
        return compute(from, to, driverId, driverId == null);
    }

    @Transactional(readOnly = true)
    public StatsResponse driverStats(UUID userId, LocalDate from, LocalDate to) {
        Driver driver = driverRepository
                .findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("This account is not a driver."));
        return compute(from, to, driver.getId(), false);
    }

    private StatsResponse compute(LocalDate from, LocalDate to, UUID driverId, boolean breakdowns) {
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("The start date must be on or before the end date.");
        }
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : firstCompletedDate(driverId, end);

        Instant windowStart = start.atStartOfDay(ZONE).toInstant();
        Instant windowEnd = end.plusDays(1).atStartOfDay(ZONE).toInstant();
        List<Ride> rides = driverId == null
                ? rideRepository.findByStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        RideStatus.COMPLETED, windowStart, windowEnd)
                : rideRepository.findByStatusAndDriverIdAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                        RideStatus.COMPLETED, driverId, windowStart, windowEnd);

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

    private LocalDate firstCompletedDate(UUID driverId, LocalDate end) {
        var first = driverId == null
                ? rideRepository.findFirstByStatusOrderByCompletedAtAsc(RideStatus.COMPLETED)
                : rideRepository.findFirstByStatusAndDriverIdOrderByCompletedAtAsc(RideStatus.COMPLETED, driverId);
        LocalDate start = first.map(ride -> ride.getCompletedAt().atZone(ZONE).toLocalDate())
                .orElse(end);
        return start.isAfter(end) ? end : start;
    }

    private long count(RideStatus status, UUID driverId) {
        return driverId == null
                ? rideRepository.countByStatus(status)
                : rideRepository.countByStatusAndDriverId(status, driverId);
    }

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

    private static <T> Comparator<T> byKmDescending(
            java.util.function.Function<T, Totals> totals, java.util.function.Function<T, String> label) {
        return Comparator.<T>comparingDouble(item -> totals.apply(item).metres)
                .reversed()
                .thenComparing(label);
    }

    private static double roundKm(double km) {
        return Math.round(km * 10) / 10.0;
    }

    private static final class Totals {
        private long rides;
        private double metres;

        void add(double m) {
            rides++;
            metres += m;
        }
    }
}
