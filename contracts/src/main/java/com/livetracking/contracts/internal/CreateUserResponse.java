package com.livetracking.contracts.internal;

import java.util.UUID;

/**
 * Reply of auth-service to {@link CreateUserRequest}. Read by fleet-service, which stores the id on the new driver.
 *
 * @param userId the id of the account just created; it becomes the JWT subject of that user
 */
public record CreateUserResponse(UUID userId) {}
