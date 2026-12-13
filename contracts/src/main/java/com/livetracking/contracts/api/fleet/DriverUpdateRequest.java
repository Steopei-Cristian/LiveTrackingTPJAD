package com.livetracking.contracts.api.fleet;

import jakarta.validation.constraints.NotBlank;

public record DriverUpdateRequest(@NotBlank String name, @NotBlank String phone, @NotBlank String licenceNo) {}
