package com.livetracking.contracts.common;

/**
 * Lifecycle of a ride in fleet-service: PLANNED, then IN_PROGRESS, then COMPLETED. An in-progress ride can fall
 * back to PLANNED when its truck is deleted.
 */
public enum RideStatus {
    /** Created by a dispatcher and waiting to be started; it may or may not have a truck and driver assigned. */
    PLANNED,
    /** Started; the GPS simulator is moving the truck along the route. */
    IN_PROGRESS,
    /** The truck reached the destination; the ride is final and counts in statistics. */
    COMPLETED
}
