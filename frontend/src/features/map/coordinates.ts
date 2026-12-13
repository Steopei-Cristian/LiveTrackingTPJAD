import type { LatLon, TrackPoint } from '../../contracts/api'

/** Mapbox uses [longitude, latitude]; API contracts keep named {lat, lon} values. */
export function toMapCoordinate(point: LatLon): [number, number] {
  return [point.lon, point.lat]
}

export function routeBounds(points: LatLon[]): [[number, number], [number, number]] | null {
  if (points.length === 0) return null
  const lons = points.map((point) => point.lon)
  const lats = points.map((point) => point.lat)
  return [
    [Math.min(...lons), Math.min(...lats)],
    [Math.max(...lons), Math.max(...lats)],
  ]
}

export function trackCoordinates(points: TrackPoint[]): [number, number][] {
  return points.map(toMapCoordinate)
}
