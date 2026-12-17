export type FleetState = 'free' | 'busy' | 'stale'

/** A truck's legend state: no recent position wins over free or busy. */
export function fleetStateOf(free: boolean, stale: boolean): FleetState {
  if (stale) return 'stale'
  return free ? 'free' : 'busy'
}
