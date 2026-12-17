package com.livetracking.contracts.api.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Body of POST /auth/login, sent by the frontend (no token required) and handled by auth-service.
 *
 * @param email    the account's e-mail; must be non-blank and a well-formed address
 * @param password the clear-text password; must be non-blank
 */
public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
