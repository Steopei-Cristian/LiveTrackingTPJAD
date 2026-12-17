package com.livetracking.contracts.api.fleet;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Statistics for a period of calendar days (Europe/Bucharest), inclusive.
 * perTruck and perDriver are filled only in the dispatcher's fleet-wide view.
 */
public record StatsResponse(
        LocalDate from,
        LocalDate to,
        RideCounts rides,
        DistanceTotals distance,
        boolean distanceMeasured,
        List<DayStats> perDay,
        List<TruckStats> perTruck,
        List<DriverStats> perDriver) {

    /** completed is within the period; inProgress and planned are current counts. */
    public record RideCounts(long completed, long inProgress, long planned) {}

    public record DistanceTotals(double totalKm, double averageKmPerRide) {}

    public record DayStats(LocalDate date, long completedRides, double km) {}

    public record TruckStats(UUID vehicleId, String plate, long rides, double km) {}

    public record DriverStats(UUID driverId, String name, long rides, double km) {}
}
