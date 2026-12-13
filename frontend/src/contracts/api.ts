// Mirrors the Java records in contracts/src/main/java/com/livetracking/contracts.
// Change both sides together.

export type Role = 'DISPATCHER' | 'DRIVER'
export type RideStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED'

export interface LatLon {
  lat: number
  lon: number
}

export interface Place extends LatLon {
  label: string
}

export interface ErrorResponse {
  status: number
  message: string
}

// auth
export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  token: string
  userId: string
  role: Role
}

// fleet
export interface VehicleRequest {
  plate: string
  model: string
  depotLat: number
  depotLon: number
}

export interface VehicleResponse extends VehicleRequest {
  id: string
  free: boolean
}

export interface DriverCreateRequest {
  email: string
  password: string
  name: string
  phone: string
  licenceNo: string
}

export interface DriverUpdateRequest {
  name: string
  phone: string
  licenceNo: string
}

export interface DriverResponse extends DriverUpdateRequest {
  id: string
  userId: string
  free: boolean
}

export interface RideRequest {
  origin: Place
  destination: Place
}

export interface RideResponse {
  id: string
  origin: Place
  destination: Place
  route: LatLon[]
  distanceM: number
  durationS: number
  status: RideStatus
  vehicleId: string | null
  driverId: string | null
  createdAt: string
  startedAt: string | null
  completedAt: string | null
}

export interface AssignmentRequest {
  vehicleId: string
  driverId: string
}

export interface SuggestedVehicleResponse {
  vehicleId: string
  plate: string
  model: string
  distanceM: number | null
}

export interface FleetSummaryResponse {
  vehiclesTotal: number
  vehiclesFree: number
  driversTotal: number
  driversFree: number
  ridesPlanned: number
  ridesInProgress: number
  ridesCompleted: number
}

// tracking
export interface TrackPoint extends LatLon {
  recordedAt: string
}

export interface RideTrackResponse {
  rideId: string
  points: TrackPoint[]
}
