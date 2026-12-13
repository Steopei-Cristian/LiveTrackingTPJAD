import type { LivePosition } from '../live/positionStore'
import type { MapTruck } from './MapCanvas'

export function trucksFromPositions<T extends { id: string; plate: string; free: boolean; depotLat: number; depotLon: number }>(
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
      heading: position?.heading ?? 0,
      stale: !position || position.stale,
    }
  })
}
