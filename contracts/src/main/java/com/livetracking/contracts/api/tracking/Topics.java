package com.livetracking.contracts.api.tracking;

import java.util.UUID;

/** STOMP destinations served by tracking-service on the /ws endpoint. */
public final class Topics {
    /** Every truck. DISPATCHER only. */
    public static final String POSITIONS = "/topic/positions";

    /** Ride notifications. DISPATCHER only. */
    public static final String NOTIFICATIONS = "/topic/notifications";

    /** Common beginning of the per-driver destinations. */
    private static final String DRIVER_PREFIX = "/topic/drivers/";

    /**
     * Builds the destination of one driver's truck while on a ride. Only that DRIVER may subscribe to it.
     *
     * @param driverUserId the auth user id of the driver (not the fleet driver id); must not be null
     * @return the destination, for example {@code /topic/drivers/<id>}
     */
    public static String driver(UUID driverUserId) {
        return DRIVER_PREFIX + driverUserId;
    }

    /** Not instantiable: this class only holds constants and a factory method. */
    private Topics() {}
}
