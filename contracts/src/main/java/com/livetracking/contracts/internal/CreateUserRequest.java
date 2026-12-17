package com.livetracking.contracts.internal;

import com.livetracking.contracts.common.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Body of the service-to-service call that creates a login. Sent by fleet-service when a dispatcher creates a
 * driver, and received by auth-service on {@link InternalPaths#USERS}. Not routed by the gateway.
 *
 * @param email    the login name; must be non-blank and a well-formed e-mail address, and unique in auth-service
 * @param password the clear-text initial password; must be non-blank (auth-service stores only its hash)
 * @param role     the role granted to the new account; must not be null
 */
public record CreateUserRequest(@NotBlank @Email String email, @NotBlank String password, @NotNull Role role) {}
