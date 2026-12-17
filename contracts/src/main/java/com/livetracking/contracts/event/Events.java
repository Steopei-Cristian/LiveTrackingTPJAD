package com.livetracking.contracts.event;

/** The single topic exchange and the routing key of every event. */
public final class Events {
    public static final String EXCHANGE = "trucks.events";

    public static final String VEHICLE_CREATED = "vehicle.created";
    public static final String VEHICLE_DELETED = "vehicle.deleted";
    public static final String RIDE_STARTED = "ride.started";
    public static final String RIDE_COMPLETED = "ride.completed";
    public static final String GPS_POSITION = "gps.position";
    public static final String SIMULATOR_STARTED = "simulator.started";
    public static final String NOTIFICATION_CREATED = "notification.created";

    private Events() {}
}
