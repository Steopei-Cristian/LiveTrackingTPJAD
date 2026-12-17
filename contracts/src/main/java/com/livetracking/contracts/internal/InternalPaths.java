package com.livetracking.contracts.internal;

/**
 * Service-to-service endpoints. The gateway never routes /internal/**. Each constant is served by one service and
 * called over plain HTTP by another service on the Docker network.
 */
public final class InternalPaths {
    /** auth-service: POST creates a login, DELETE /{id} removes it. */
    public static final String USERS = "/internal/users";
    /** fleet-service: GET returns every truck with its depot. */
    public static final String VEHICLES = "/internal/vehicles";
    /** tracking-service: POST orders the given trucks by distance from a point. */
    public static final String VEHICLES_NEAREST = "/internal/vehicles/nearest";
    /** tracking-service: POST measures the driven length of the given rides from their GPS points. */
    public static final String RIDES_DRIVEN_DISTANCE = "/internal/rides/driven-distance";

    /** Not instantiable: this class only holds constants. */
    private InternalPaths() {}
}
