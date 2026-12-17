package com.livetracking.contracts.api.fleet;

import java.util.UUID;

/**
 * A driver as returned by fleet-service to the frontend.
 *
 * @param id        the fleet driver id
 * @param userId    the driver's login id in auth-service (the JWT subject)
 * @param name      the driver's full name
 * @param phone     the driver's phone number
 * @param licenceNo the driver's licence number
 * @param free      true when the driver has no planned or in-progress ride
 */
public record DriverResponse(UUID id, UUID userId, String name, String phone, String licenceNo, boolean free) {}
