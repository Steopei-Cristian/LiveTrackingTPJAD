package com.livetracking.contracts.api.auth;

/**
 * Claim names in the RS256 token. The subject is the user id. auth-service writes the claims; the gateway and the
 * other services read them.
 */
public final class JwtClaims {
    /** Name of the claim holding the user's {@link com.livetracking.contracts.common.Role}. */
    public static final String ROLE = "role";

    /** Not instantiable: this class only holds constants. */
    private JwtClaims() {}
}
