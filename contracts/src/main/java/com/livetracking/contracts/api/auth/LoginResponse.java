package com.livetracking.contracts.api.auth;

import com.livetracking.contracts.common.Role;
import java.util.UUID;

/**
 * Reply to a successful login, read by the frontend, which keeps the token and sends it on every later request.
 *
 * @param token  the signed RS256 JWT
 * @param userId the authenticated user's id (also the token's subject)
 * @param role   the user's role, used by the frontend to choose the dispatcher or driver screens
 */
public record LoginResponse(String token, UUID userId, Role role) {}
