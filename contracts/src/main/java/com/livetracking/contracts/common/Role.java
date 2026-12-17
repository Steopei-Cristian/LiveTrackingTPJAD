package com.livetracking.contracts.common;

/** The two kinds of user, stored in auth-service and carried in the JWT role claim. */
public enum Role {
    /** Manages the fleet: sees every truck, creates rides and drivers, receives notifications. */
    DISPATCHER,
    /** Drives a truck: sees only their own rides and their own truck while on a ride. */
    DRIVER
}
