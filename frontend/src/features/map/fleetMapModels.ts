import type { LivePosition } from '../live/positionStore'
import type { MapTruck } from './MapCanvas'

/**
 * Builds the map's truck markers from the vehicle list and the live positions. A vehicle with no
 * live position yet is drawn at its depot and flagged stale, as is one whose last position is stale.
 *
 * @param vehicles vehicles with id, plate, free flag and depot coordinates.
 * @param positions latest live positions keyed by vehicle id.
 * @returns one {@link MapTruck} per vehicle, in the same order.
 */
export function trucksFromPositions<T extends {
  /** Vehicle id, the key into `positions`. */
  id: string
  /** Licence plate, used as the marker label. */
  plate: string
  /** Whether the truck is free (not on a ride). */
  free: boolean
  /** Depot latitude, where the truck is drawn until a live position arrives. */
  depotLat: number
  /** Depot longitude. */
  depotLon: number
}>(
  vehicles: T[],
  positions: ReadonlyMap<string, LivePosition>,
): MapTruck[] {
  return vehicles.map((vehicle) => {
    const position = positions.get(vehicle.id)
    return {
      id: vehicle.id,
      label: vehicle.plate,
      free: vehicle.free,
      position: position ?? { lat: vehicle.depotLat, lon: vehicle.depotLon },
      stale: !position || position.stale,
    }
  })
}
