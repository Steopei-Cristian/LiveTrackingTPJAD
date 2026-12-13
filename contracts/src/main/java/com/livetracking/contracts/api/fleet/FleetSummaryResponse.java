package com.livetracking.contracts.api.fleet;

public record FleetSummaryResponse(
        long vehiclesTotal,
        long vehiclesFree,
        long driversTotal,
        long driversFree,
        long ridesPlanned,
        long ridesInProgress,
        long ridesCompleted) {}
