/**
 * REST contracts shared with the backend.
 *
 * Mirrors the Java records in `contracts/src/main/java/com/livetracking/contracts`. Change both
 * sides together. Ids are UUID strings, timestamps are ISO-8601 instants (UTC), distances in the
 * ride and tracking types are metres and durations are seconds unless a name says otherwise.
 *
 * @module
 */

/** Role of a user; decides which pages and endpoints the user may use. */
export type Role = 'DISPATCHER' | 'DRIVER'

/** Lifecycle of a ride: planned, then started by its driver, then completed on arrival. */
export type RideStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED'

/** A WGS84 coordinate. Latitude first, unlike GeoJSON. */
export interface LatLon {
  /** Latitude in degrees, -90 to 90. */
  lat: number
  /** Longitude in degrees, -180 to 180. */
  lon: number
}

/** A named point: a ride's origin or destination. */
export interface Place extends LatLon {
  /** Display name, usually the address chosen in the search box. Never blank. */
  label: string
}

/** The one error body every service returns for a non-2xx answer. */
export interface ErrorResponse {
  /** HTTP status code. */
  status: number
  /** Message safe to show to the user. */
  message: string
}

// auth

/** Body of `POST /api/auth/login`. */
export interface LoginRequest {
  /** Account email. */
  email: string
  /** Plain-text password, sent over the gateway only. */
  password: string
}

/** Answer of `POST /api/auth/login`. */
export interface LoginResponse {
  /** Signed JWT to send as `Authorization: Bearer`. */
  token: string
  /** Id of the authenticated user. */
  userId: string
  /** Role of the authenticated user. */
  role: Role
}

// fleet

/** Body to create or update a vehicle (`POST /api/vehicles`, `PUT /api/vehicles/{id}`). */
export interface VehicleRequest {
  /** Licence plate, unique in the fleet. */
  plate: string
  /** Truck model description. */
  model: string
  /** Depot latitude in degrees: where the truck is parked while idle. */
  depotLat: number
  /** Depot longitude in degrees. */
  depotLon: number
}

/** A vehicle as returned by `GET /api/vehicles`. */
export interface VehicleResponse extends VehicleRequest {
  /** Vehicle id. */
  id: string
  /** True when the vehicle is not assigned to an unfinished ride. */
  free: boolean
}

/** Body of `POST /api/drivers`: creates the driver together with a DRIVER login. */
export interface DriverCreateRequest {
  /** Login email for the new account. */
  email: string
  /** Initial password, at least 8 characters. */
  password: string
  /** Full name. */
  name: string
  /** Contact phone number. */
  phone: string
  /** Driving licence number. */
  licenceNo: string
}

/** Body of `PUT /api/drivers/{id}`; the login itself cannot be changed here. */
export interface DriverUpdateRequest {
  /** Full name. */
  name: string
  /** Contact phone number. */
  phone: string
  /** Driving licence number. */
  licenceNo: string
}

/** A driver as returned by `GET /api/drivers`. */
export interface DriverResponse extends DriverUpdateRequest {
  /** Fleet driver id; this is the id used by `RideResponse.driverId` and assignments. */
  id: string
  /** Id of the driver's login account in the auth service. */
  userId: string
  /** True when the driver is not assigned to an unfinished ride. */
  free: boolean
}

/** Body to create or update a ride (`POST /api/rides`, `PUT /api/rides/{id}`). */
export interface RideRequest {
  /** Where the ride starts. */
  origin: Place
  /** Where the ride ends. */
  destination: Place
}

/** A ride as returned by `GET /api/rides`. */
export interface RideResponse {
  /** Ride id. */
  id: string
  /** Where the ride starts. */
  origin: Place
  /** Where the ride ends. */
  destination: Place
  /** Planned route as an ordered polyline from origin to destination. */
  route: LatLon[]
  /** Length of the planned route in metres. */
  distanceM: number
  /** Estimated driving time of the planned route in seconds. */
  durationS: number
  /** Current lifecycle state. */
  status: RideStatus
  /** Assigned vehicle; null until the ride is assigned. */
  vehicleId: string | null
  /** Assigned fleet driver id; null until the ride is assigned. */
  driverId: string | null
  /** When the ride was created (ISO-8601). */
  createdAt: string
  /** When the driver started it (ISO-8601); null until then. */
  startedAt: string | null
  /** When it was completed (ISO-8601); null until then. */
  completedAt: string | null
}

/** Body of `PUT /api/rides/{id}/assignment`: who drives the ride and in what. */
export interface AssignmentRequest {
  /** A free vehicle. */
  vehicleId: string
  /** A free fleet driver. */
  driverId: string
}

/** A vehicle proposed for a ride (`GET /api/rides/{id}/suggested-vehicles`), nearest first. */
export interface SuggestedVehicleResponse {
  /** Vehicle id. */
  vehicleId: string
  /** Licence plate. */
  plate: string
  /** Truck model description. */
  model: string
  /** Distance in metres from the truck's last known position to the ride's origin; null when the truck has no known position. */
  distanceM: number | null
}

/** Counters for the live map header (`GET /api/fleet/summary`). */
export interface FleetSummaryResponse {
  /** All vehicles. */
  vehiclesTotal: number
  /** Vehicles with no unfinished ride. */
  vehiclesFree: number
  /** All drivers. */
  driversTotal: number
  /** Drivers with no unfinished ride. */
  driversFree: number
  /** Rides waiting to be started. */
  ridesPlanned: number
  /** Rides under way now. */
  ridesInProgress: number
  /** Rides finished, all time. */
  ridesCompleted: number
}

// tracking

/** One recorded GPS fix of a truck. */
export interface TrackPoint extends LatLon {
  /** When the fix was recorded (ISO-8601). */
  recordedAt: string
}

/** The path a truck actually drove during a ride. */
export interface RideTrackResponse {
  /** Ride the points belong to. */
  rideId: string
  /** Recorded fixes, oldest first. */
  points: TrackPoint[]
}

/**
 * Statistics for a period: `GET /api/stats` (dispatcher, fleet-wide) and `GET /api/stats/me`
 * (driver, own rides only). Dates are calendar days (YYYY-MM-DD) in Europe/Bucharest, inclusive.
 */
export interface StatsResponse {
  /** First day of the period (YYYY-MM-DD), inclusive. */
  from: string
  /** Last day of the period (YYYY-MM-DD), inclusive. */
  to: string
  /** Ride counters. */
  rides: {
    /** Rides completed within the period. */
    completed: number
    /** Rides in progress right now. */
    inProgress: number
    /** Rides planned right now. */
    planned: number
  }
  /** Distance driven by the completed rides of the period. */
  distance: {
    /** Sum in kilometres. */
    totalKm: number
    /** Mean kilometres per completed ride. */
    averageKmPerRide: number
  }
  /** True when the distances are measured from recorded GPS points; false when the tracking service was unavailable and planned route lengths were used instead. */
  distanceMeasured: boolean
  /** One entry per calendar day of the period. */
  perDay: {
    /** Calendar day (YYYY-MM-DD). */
    date: string
    /** Rides completed that day. */
    completedRides: number
    /** Kilometres driven that day. */
    km: number
  }[]
  /** Per-truck totals. Filled only in the dispatcher's fleet-wide view. */
  perTruck: {
    /** Vehicle id. */
    vehicleId: string
    /** Licence plate. */
    plate: string
    /** Rides completed in the period. */
    rides: number
    /** Kilometres driven in the period. */
    km: number
  }[]
  /** Per-driver totals. Filled only in the dispatcher's fleet-wide view. */
  perDriver: {
    /** Fleet driver id. */
    driverId: string
    /** Driver's full name. */
    name: string
    /** Rides completed in the period. */
    rides: number
    /** Kilometres driven in the period. */
    km: number
  }[]
}

/** Kind of event a notification reports. */
export type NotificationType = 'RIDE_STARTED' | 'RIDE_COMPLETED'

/**
 * A dispatcher notification (`GET /api/notifications`, also pushed live on
 * `/topic/notifications`); mark one read with `POST /api/notifications/{id}/read`.
 */
export interface NotificationResponse {
  /** Notification id. */
  id: string
  /** What happened. */
  type: NotificationType
  /** Ride the event belongs to. */
  rideId: string
  /** Vehicle of the ride; null when it is no longer known. */
  vehicleId: string | null
  /** Short headline. */
  title: string
  /** One-line detail text. */
  body: string
  /** When the event was recorded (ISO-8601). */
  createdAt: string
  /** True once the dispatcher has marked it read. */
  read: boolean
}

/** Answer of `GET /api/notifications` (read them all with `POST /api/notifications/read-all`). */
export interface NotificationListResponse {
  /** Number of unread notifications in total. */
  unreadCount: number
  /** Notifications, newest first. */
  notifications: NotificationResponse[]
}
