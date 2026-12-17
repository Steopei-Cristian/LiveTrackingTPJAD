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

const EARTH_RADIUS_M = 6_371_000

function metresBetween(a: LatLon, b: LatLon): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180
  const dLat = toRad(b.lat - a.lat)
  const dLon = toRad(b.lon - a.lon)
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLon / 2) ** 2
  return 2 * EARTH_RADIUS_M * Math.asin(Math.sqrt(h))
}

/**
 * How far along a route a position is, in metres: the route length up to the route point nearest
 * the position. Good enough for a progress bar; it does not project onto segments.
 */
export function metresAlongRoute(route: LatLon[], position: LatLon): number {
  if (route.length < 2) return 0
  let nearest = 0
  let nearestDistance = Infinity
  route.forEach((point, index) => {
    const distance = metresBetween(point, position)
    if (distance < nearestDistance) {
      nearestDistance = distance
      nearest = index
    }
  })
  let total = 0
  for (let index = 1; index <= nearest; index += 1) total += metresBetween(route[index - 1], route[index])
  return total
}
