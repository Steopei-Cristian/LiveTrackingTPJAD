package com.livetracking.contracts.api.auth;

/** Claim names in the RS256 token. The subject is the user id. */
public final class JwtClaims {
    public static final String ROLE = "role";

    private JwtClaims() {}
}
