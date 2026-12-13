package com.livetracking.contracts.api.auth;

import com.livetracking.contracts.common.Role;
import java.util.UUID;

public record LoginResponse(String token, UUID userId, Role role) {}
