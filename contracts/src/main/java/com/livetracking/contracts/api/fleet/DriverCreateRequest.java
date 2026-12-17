package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body sent by a dispatcher to fleet-service to create a driver. email and password become the driver's login in
 * auth-service.
 *
 * @param email     the login name; non-blank, well-formed address
 * @param password  the initial password; non-blank, at least 8 characters
 * @param name      the driver's full name; non-blank
 * @param phone     the driver's phone number; non-blank
 * @param licenceNo the driver's licence number; non-blank
 */
public record DriverCreateRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String password,
        @NotBlank String name,
        @NotBlank String phone,
        @NotBlank String licenceNo) {}
