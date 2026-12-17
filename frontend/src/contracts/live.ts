/**
 * Live (WebSocket/STOMP) contracts.
 *
 * Mirrors `contracts/.../api/tracking/PositionMessage.java` and `Topics.java`.
 *
 * @module
 */

/** A truck's position as pushed to browsers on the live topics. */
export interface PositionMessage {
  /** Vehicle the fix belongs to. */
  vehicleId: string
  /** Ride in progress; null while the truck is idle. */
  rideId: string | null
  /** Latitude in degrees. */
  lat: number
  /** Longitude in degrees. */
  lon: number
  /** Direction of travel in degrees clockwise from north. */
  heading: number
  /** Speed in kilometres per hour. */
  speedKmh: number
  /** When the fix was recorded (ISO-8601). */
  recordedAt: string
}

/** STOMP destinations the gateway publishes to. The gateway checks the role on each subscription. */
export const topics = {
  /** Every truck. Dispatchers only. */
  positions: '/topic/positions',
  /** Ride notifications (NotificationResponse). Dispatchers only. */
  notifications: '/topic/notifications',
  /**
   * One driver's truck while on a ride. Only that driver may subscribe.
   *
   * @param driverUserId - Auth user id of the driver (not the fleet driver id).
   * @returns The destination to subscribe to.
   */
  driver: (driverUserId: string) => `/topic/drivers/${driverUserId}`,
}
