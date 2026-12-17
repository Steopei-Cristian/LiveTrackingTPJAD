package com.livetracking.contracts.api.fleet;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Statistics for a period of calendar days (Europe/Bucharest), inclusive. Returned by fleet-service to the
 * frontend; perTruck and perDriver are filled only in the dispatcher's fleet-wide view.
 *
 * @param from             first day of the period
 * @param to               last day of the period
 * @param rides            ride counters
 * @param distance         distance totals in kilometres
 * @param distanceMeasured true when distances come from the stored GPS points; false when tracking-service could
 *                         not be reached and planned route lengths were used instead
 * @param perDay           one entry per day of the period
 * @param perTruck         one entry per truck, or empty outside the dispatcher's fleet-wide view
 * @param perDriver        one entry per driver, or empty outside the dispatcher's fleet-wide view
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

    /**
     * Ride counters. completed is within the period; inProgress and planned are current counts.
     *
     * @param completed  rides completed within the period
     * @param inProgress rides being driven now
     * @param planned    rides waiting to start
     */
    public record RideCounts(long completed, long inProgress, long planned) {}

    /**
     * Distance driven by the rides completed in the period.
     *
     * @param totalKm          total distance in kilometres
     * @param averageKmPerRide total divided by the number of completed rides, in kilometres
     */
    public record DistanceTotals(double totalKm, double averageKmPerRide) {}

    /**
     * Figures of one calendar day.
     *
     * @param date           the day
     * @param completedRides rides completed on that day
     * @param km             distance of those rides in kilometres
     */
    public record DayStats(LocalDate date, long completedRides, double km) {}

    /**
     * Figures of one truck over the period.
     *
     * @param vehicleId the truck's id
     * @param plate     the truck's licence plate
     * @param rides     rides completed by the truck
     * @param km        distance driven in kilometres
     */
    public record TruckStats(UUID vehicleId, String plate, long rides, double km) {}

    /**
     * Figures of one driver over the period.
     *
     * @param driverId the fleet driver id
     * @param name     the driver's name
     * @param rides    rides completed by the driver
     * @param km       distance driven in kilometres
     */
    public record DriverStats(UUID driverId, String name, long rides, double km) {}
}
