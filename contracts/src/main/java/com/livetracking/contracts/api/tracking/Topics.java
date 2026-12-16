package com.livetracking.contracts.api.tracking;

import java.util.UUID;

/** STOMP destinations served by tracking-service on the /ws endpoint. */
public final class Topics {
    /** Every truck. DISPATCHER only. */
    public static final String POSITIONS = "/topic/positions";

    /** Ride notifications. DISPATCHER only. */
    public static final String NOTIFICATIONS = "/topic/notifications";

    private static final String DRIVER_PREFIX = "/topic/drivers/";

    /** One driver's truck while on a ride. Only that DRIVER may subscribe. */
    public static String driver(UUID driverUserId) {
        return DRIVER_PREFIX + driverUserId;
    }

    private Topics() {}
}
