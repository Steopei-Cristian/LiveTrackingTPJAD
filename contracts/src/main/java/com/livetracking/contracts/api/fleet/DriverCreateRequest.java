package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** email and password become the driver's login in auth-service. */
public record DriverCreateRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String password,
        @NotBlank String name,
        @NotBlank String phone,
        @NotBlank String licenceNo) {}
