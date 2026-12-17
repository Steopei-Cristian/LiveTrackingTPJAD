package com.livetracking.contracts.event;

/** One queue per consuming service and event. The owner of a queue declares and binds it. */
public final class Queues {
    public static final String SIMULATOR_VEHICLE_CREATED = "simulator.vehicle.created";
    public static final String SIMULATOR_VEHICLE_DELETED = "simulator.vehicle.deleted";
    public static final String SIMULATOR_RIDE_STARTED = "simulator.ride.started";

    public static final String TRACKING_GPS_POSITION = "tracking.gps.position";
    public static final String TRACKING_VEHICLE_DELETED = "tracking.vehicle.deleted";
    public static final String TRACKING_RIDE_STARTED = "tracking.ride.started";
    public static final String TRACKING_RIDE_COMPLETED = "tracking.ride.completed";
    public static final String TRACKING_SIMULATOR_STARTED = "tracking.simulator.started";
    public static final String TRACKING_NOTIFICATION_CREATED = "tracking.notification.created";

    public static final String FLEET_RIDE_COMPLETED = "fleet.ride.completed";
    public static final String FLEET_SIMULATOR_STARTED = "fleet.simulator.started";

    private Queues() {}
}
