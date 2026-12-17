import { config } from '../../config'
import type { LatLon } from '../../contracts/api'

/** Driving route returned by {@link fetchRoutePreview}. */
export interface RoutePreview {
  /** Route polyline from origin to destination, in travel order. */
  route: LatLon[]
  /** Route length in metres. */
  distanceM: number
  /** Estimated driving time in seconds. */
  durationS: number
}

// Subset of the Mapbox Directions v5 response that is used here.
interface DirectionsResponse {
  routes?: { distance: number; duration: number; geometry?: { coordinates?: [number, number][] } }[]
}

/** Error message of {@link fetchRoutePreview} when Mapbox finds no usable route; the UI shows it verbatim. */
export const NO_ROUTE_MESSAGE = 'No route could be found between these points.'

/**
 * Driving route between two points, for the preview before a ride is saved.
 * Same request as fleet-service's RouteClient, so the preview matches the saved route.
 * Calls Mapbox Directions v5 (`/directions/v5/mapbox/driving/{lon,lat;lon,lat}`, full GeoJSON geometry)
 * with the public `MAPBOX_TOKEN`.
 *
 * @param origin where the route starts.
 * @param destination where the route ends.
 * @returns the route polyline with its distance in metres and duration in seconds.
 * @throws Error with {@link NO_ROUTE_MESSAGE} when Mapbox answers with an error status, no route, or a route of fewer than two points.
 * @throws Error ("The route could not be loaded. Check your connection...") when the request itself fails.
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
