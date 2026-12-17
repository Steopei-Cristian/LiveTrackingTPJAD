import { config } from '../../config'
import type { Place } from '../../contracts/api'

// Subset of a Mapbox Geocoding v6 feature that is used here.
interface GeocodeFeature {
  geometry?: {
    coordinates?: [number, number]
  }
  properties?: {
    full_address?: string
    name?: string
    place_formatted?: string
  }
}

// Subset of the Mapbox Geocoding v6 response.
interface GeocodeResponse {
  features?: GeocodeFeature[]
}

// lon,lat of Cluj-Napoca; biases results towards the fleet's home city.
const CLUJ_PROXIMITY = '23.6236,46.7712'

/**
 * Looks up addresses with the Mapbox Geocoding v6 forward API (`https://api.mapbox.com/search/geocode/v6/forward`,
 * at most 5 results, biased towards Cluj-Napoca, authenticated with the public `MAPBOX_TOKEN`).
 * It never throws on a bad response: failures yield no suggestions.
 *
 * @param text what the user typed; shorter than 3 characters (after trimming) returns [] without a request.
 * @returns matching places with `lat`, `lon` and a display `label`; [] when nothing matched or the response was not OK. A network failure rejects with the fetch error.
 */
export async function searchAddress(text: string): Promise<Place[]> {
  const query = text.trim()
  if (query.length < 3) return []

  const url =
    `https://api.mapbox.com/search/geocode/v6/forward` +
    `?q=${encodeURIComponent(query)}` +
    `&limit=5` +
    `&proximity=${CLUJ_PROXIMITY}` +
    `&access_token=${encodeURIComponent(config.mapboxToken)}`

  const response = await fetch(url)
  if (!response.ok) return []

  const data = (await response.json()) as GeocodeResponse
  const features = data.features ?? []

  return features.flatMap((feature) => {
    const coords = feature.geometry?.coordinates
    if (!coords || coords.length < 2) return []
    const [lon, lat] = coords
    const props = feature.properties
    // Prefer Mapbox's full address, then "name, place", then raw coordinates, so a suggestion is never blank.
    const label =
      props?.full_address ||
      [props?.name, props?.place_formatted].filter(Boolean).join(', ') ||
      `${lat.toFixed(4)}, ${lon.toFixed(4)}`
    return [{ lat, lon, label }]
  })
}
