package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.NotBlank;

/**
 * Body sent by a dispatcher to fleet-service to edit a driver's details. The login cannot be changed.
 *
 * @param name      the driver's full name; non-blank
 * @param phone     the driver's phone number; non-blank
 * @param licenceNo the driver's licence number; non-blank
 */
public record DriverUpdateRequest(@NotBlank String name, @NotBlank String phone, @NotBlank String licenceNo) {}
