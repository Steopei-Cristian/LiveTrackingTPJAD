package com.livetracking.contracts.api.fleet;

/**
 * Fleet-wide counters returned by fleet-service to the dispatcher's dashboard.
 *
 * @param vehiclesTotal   number of trucks
 * @param vehiclesFree    number of trucks not on a ride in progress
 * @param driversTotal    number of drivers
 * @param driversFree     number of drivers not on a ride in progress
 * @param ridesPlanned    number of rides waiting to start
 * @param ridesInProgress number of rides being driven now
 * @param ridesCompleted  number of finished rides
 */
public record FleetSummaryResponse(
        long vehiclesTotal,
        long vehiclesFree,
        long driversTotal,
        long driversFree,
        long ridesPlanned,
        long ridesInProgress,
        long ridesCompleted) {}
