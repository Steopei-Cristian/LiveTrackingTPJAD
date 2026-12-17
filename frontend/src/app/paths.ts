import type { Role } from '../contracts/api'

/** URL path of every page in the app; the router, the nav links and redirects all read from here. */
export const paths = {
  /** Public login page. */
  login: '/login',
  /** Dispatcher live map; also the dispatcher's home. */
  map: '/map',
  /** Dispatcher ride management. */
  rides: '/rides',
  /** Dispatcher vehicle management. */
  vehicles: '/vehicles',
  /** Dispatcher driver management. */
  drivers: '/drivers',
  /** Driver's current ride; also the driver's home. */
  driverRide: '/ride',
  /** Driver's completed rides. */
  history: '/history',
  /** Dispatcher statistics. */
  dashboard: '/dashboard',
  /** Driver's own statistics. */
  driverDashboard: '/my-dashboard',
} as const

/**
 * Where a role lands after login, and where it is sent from a route it may not open.
 *
 * @param role - Role of the signed-in user.
 * @returns The map for a dispatcher, the current-ride page for a driver.
 */
export function homeFor(role: Role): string {
  return role === 'DISPATCHER' ? paths.map : paths.driverRide
}
