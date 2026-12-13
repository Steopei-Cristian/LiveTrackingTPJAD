package com.livetracking.contracts.api.fleet;

import java.util.UUID;

public record DriverResponse(UUID id, UUID userId, String name, String phone, String licenceNo, boolean free) {}
