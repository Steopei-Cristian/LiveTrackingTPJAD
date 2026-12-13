import { config } from '../../config'
import type { Place } from '../../contracts/api'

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

interface GeocodeResponse {
  features?: GeocodeFeature[]
}

const CLUJ_PROXIMITY = '23.6236,46.7712'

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
    const label =
      props?.full_address ||
      [props?.name, props?.place_formatted].filter(Boolean).join(', ') ||
      `${lat.toFixed(4)}, ${lon.toFixed(4)}`
    return [{ lat, lon, label }]
  })
}
