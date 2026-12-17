import type { Role } from '../contracts/api'

export const paths = {
  login: '/login',
  map: '/map',
  rides: '/rides',
  vehicles: '/vehicles',
  drivers: '/drivers',
  driverRide: '/ride',
  history: '/history',
  dashboard: '/dashboard',
  driverDashboard: '/my-dashboard',
} as const

/** Where a role lands after login, and where it is sent from a route it may not open. */
export function homeFor(role: Role): string {
  return role === 'DISPATCHER' ? paths.map : paths.driverRide
}
