import { config } from '../../config'
import type { LatLon } from '../../contracts/api'

export interface RoutePreview {
  route: LatLon[]
  distanceM: number
  durationS: number
}

interface DirectionsResponse {
  routes?: { distance: number; duration: number; geometry?: { coordinates?: [number, number][] } }[]
}

export const NO_ROUTE_MESSAGE = 'No route could be found between these points.'

/**
 * Driving route between two points, for the preview before a ride is saved.
 * Same request as fleet-service's RouteClient, so the preview matches the saved route.
 */
export async function fetchRoutePreview(origin: LatLon, destination: LatLon): Promise<RoutePreview> {
  const coords = `${origin.lon},${origin.lat};${destination.lon},${destination.lat}`
  const url =
    `https://api.mapbox.com/directions/v5/mapbox/driving/${coords}` +
    `?geometries=geojson&overview=full` +
    `&access_token=${encodeURIComponent(config.mapboxToken)}`

  let response: Response
  try {
    response = await fetch(url)
  } catch {
    throw new Error('The route could not be loaded. Check your connection and try again.')
  }
  if (!response.ok) throw new Error(NO_ROUTE_MESSAGE)
  const data = (await response.json()) as DirectionsResponse
  const first = data.routes?.[0]
  const points = first?.geometry?.coordinates ?? []
  if (!first || points.length < 2) throw new Error(NO_ROUTE_MESSAGE)
  return {
    route: points.map(([lon, lat]) => ({ lat, lon })),
    distanceM: first.distance,
    durationS: first.duration,
  }
}
