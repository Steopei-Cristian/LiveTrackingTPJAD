/** Legend state of a truck, shared by markers, list rows and chips. */
export type FleetState = 'free' | 'busy' | 'stale'

/**
 * A truck's legend state: no recent position wins over free or busy.
 *
 * @param free - Whether the vehicle has no unfinished ride.
 * @param stale - Whether the truck has no recent position (never reported, or the last fix is old).
 * @returns `stale` if stale, otherwise `free` or `busy`.
 */
export function fleetStateOf(free: boolean, stale: boolean): FleetState {
  if (stale) return 'stale'
  return free ? 'free' : 'busy'
}
