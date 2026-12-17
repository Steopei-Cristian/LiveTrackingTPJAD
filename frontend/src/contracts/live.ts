// Mirrors contracts/.../api/tracking/PositionMessage.java and Topics.java.

export interface PositionMessage {
  vehicleId: string
  /** null while the truck is idle */
  rideId: string | null
  lat: number
  lon: number
  /** degrees clockwise from north */
  heading: number
  speedKmh: number
  recordedAt: string
}

export const topics = {
  /** Every truck. Dispatchers only. */
  positions: '/topic/positions',
  /** Ride notifications (NotificationResponse). Dispatchers only. */
  notifications: '/topic/notifications',
  /** One driver's truck while on a ride. Only that driver may subscribe. */
  driver: (driverUserId: string) => `/topic/drivers/${driverUserId}`,
}
