package com.livetracking.contracts.event;

/**
 * The single topic exchange and the routing key of every event. Needs RabbitMQ: publishers send to
 * {@link #EXCHANGE} with one of the routing keys, and each consumer binds its own queue (see {@link Queues}).
 */
public final class Events {
    /** Name of the RabbitMQ topic exchange all services publish to. */
    public static final String EXCHANGE = "trucks.events";

    /** Published by fleet-service when a truck is created; carries a {@link VehicleCreatedEvent}. */
    public static final String VEHICLE_CREATED = "vehicle.created";
    /** Published by fleet-service when a truck is deleted; carries a {@link VehicleDeletedEvent}. */
    public static final String VEHICLE_DELETED = "vehicle.deleted";
    /** Published by fleet-service when a driver starts a ride; carries a {@link RideStartedEvent}. */
    public static final String RIDE_STARTED = "ride.started";
    /** Published by the GPS simulator when a truck reaches its destination; carries a {@link RideCompletedEvent}. */
    public static final String RIDE_COMPLETED = "ride.completed";
    /** Published by the GPS simulator on every tick; carries a {@link GpsPositionEvent}. */
    public static final String GPS_POSITION = "gps.position";
    /** Published by the GPS simulator when it boots; carries a {@link SimulatorStartedEvent}. */
    public static final String SIMULATOR_STARTED = "simulator.started";
    /** Published by fleet-service when a notification is stored; carries a {@link NotificationCreatedEvent}. */
    public static final String NOTIFICATION_CREATED = "notification.created";

    /** Not instantiable: this class only holds constants. */
    private Events() {}
}
