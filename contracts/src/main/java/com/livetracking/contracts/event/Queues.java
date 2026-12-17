package com.livetracking.contracts.event;

/**
 * One queue per consuming service and event. The owner of a queue declares and binds it to the exchange
 * {@link Events#EXCHANGE}. Needs RabbitMQ; the prefix of each name is the service that consumes it.
 */
public final class Queues {
    /** gps-simulator: receives {@link Events#VEHICLE_CREATED} to start simulating the new truck. */
    public static final String SIMULATOR_VEHICLE_CREATED = "simulator.vehicle.created";
    /** gps-simulator: receives {@link Events#VEHICLE_DELETED} to stop simulating the truck. */
    public static final String SIMULATOR_VEHICLE_DELETED = "simulator.vehicle.deleted";
    /** gps-simulator: receives {@link Events#RIDE_STARTED} to drive the truck along the route. */
    public static final String SIMULATOR_RIDE_STARTED = "simulator.ride.started";

    /** tracking-service: receives {@link Events#GPS_POSITION} to store and broadcast positions. */
    public static final String TRACKING_GPS_POSITION = "tracking.gps.position";
    /** tracking-service: receives {@link Events#VEHICLE_DELETED} to delete the truck's stored data. */
    public static final String TRACKING_VEHICLE_DELETED = "tracking.vehicle.deleted";
    /** tracking-service: receives {@link Events#RIDE_STARTED} to record the ride's start. */
    public static final String TRACKING_RIDE_STARTED = "tracking.ride.started";
    /** tracking-service: receives {@link Events#RIDE_COMPLETED} to record the ride's end. */
    public static final String TRACKING_RIDE_COMPLETED = "tracking.ride.completed";
    /** tracking-service: receives {@link Events#SIMULATOR_STARTED} to reset its unfinished rides. */
    public static final String TRACKING_SIMULATOR_STARTED = "tracking.simulator.started";
    /** tracking-service: receives {@link Events#NOTIFICATION_CREATED} to push it to /topic/notifications. */
    public static final String TRACKING_NOTIFICATION_CREATED = "tracking.notification.created";

    /** fleet-service: receives {@link Events#RIDE_COMPLETED} to mark the ride completed. */
    public static final String FLEET_RIDE_COMPLETED = "fleet.ride.completed";
    /** fleet-service: receives {@link Events#SIMULATOR_STARTED} to reset in-progress rides to planned. */
    public static final String FLEET_SIMULATOR_STARTED = "fleet.simulator.started";

    /** Not instantiable: this class only holds constants. */
    private Queues() {}
}
