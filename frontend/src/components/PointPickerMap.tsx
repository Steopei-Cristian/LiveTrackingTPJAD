import PlaceIcon from '@mui/icons-material/Place'
import Box from '@mui/material/Box'
import 'mapbox-gl/dist/mapbox-gl.css'
import { useEffect, useRef } from 'react'
import Map, { Marker, type MapRef } from 'react-map-gl/mapbox'
import { config } from '../config'
import type { LatLon } from '../contracts/api'
import { MAP_STYLE } from '../features/map/mapStyle'

/** Map centre when no point is chosen yet: Cluj-Napoca. */
const CLUJ_CENTER: LatLon = { lat: 46.7712, lon: 23.6236 }

/** Props of {@link PointPickerMap}. */
export interface PointPickerMapProps {
  /** The chosen point, shown as a marker; null while none is chosen. */
  value: LatLon | null
  /** Called with the clicked coordinate. */
  onChange: (point: LatLon) => void
  /** Height of the map box in pixels; defaults to 260. */
  height?: number
}

/**
 * Small Mapbox map for picking a point by clicking, such as a vehicle's depot. When `value`
 * changes (from a click or from outside, such as an address search) the map flies to it.
 *
 * @param props - See {@link PointPickerMapProps}.
 * @returns The map element.
 */
export function PointPickerMap({ value, onChange, height = 260 }: PointPickerMapProps) {
  const center = value ?? CLUJ_CENTER
  const mapRef = useRef<MapRef>(null)
  const lat = value?.lat
  const lon = value?.lon

  // Bring the chosen point into view, whether it came from the address search or a click.
  useEffect(() => {
    if (!mapRef.current || lat === undefined || lon === undefined) return
    mapRef.current.flyTo({ center: [lon, lat], zoom: Math.max(mapRef.current.getZoom(), 12), duration: 600 })
  }, [lat, lon])

  return (
    <Box sx={{ width: '100%', height, borderRadius: '12px', overflow: 'hidden', border: '1px solid', borderColor: 'divider' }}>
      <Map
        ref={mapRef}
        mapboxAccessToken={config.mapboxToken}
        initialViewState={{
          latitude: center.lat,
          longitude: center.lon,
          zoom: 11,
        }}
        mapStyle={MAP_STYLE}
        style={{ width: '100%', height: '100%' }}
        onClick={(event) => onChange({ lat: event.lngLat.lat, lon: event.lngLat.lng })}
      >
        {value && (
          <Marker longitude={value.lon} latitude={value.lat} anchor="bottom">
            <PlaceIcon color="primary" fontSize="large" sx={{ filter: 'drop-shadow(0 2px 3px rgba(14, 34, 51, 0.3))' }} />
          </Marker>
        )}
      </Map>
    </Box>
  )
}
