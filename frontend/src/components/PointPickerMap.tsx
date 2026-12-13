import PlaceIcon from '@mui/icons-material/Place'
import Box from '@mui/material/Box'
import 'mapbox-gl/dist/mapbox-gl.css'
import Map, { Marker } from 'react-map-gl/mapbox'
import { config } from '../config'
import type { LatLon } from '../contracts/api'

const CLUJ_CENTER: LatLon = { lat: 46.7712, lon: 23.6236 }

export interface PointPickerMapProps {
  value: LatLon | null
  onChange: (point: LatLon) => void
  height?: number
}

export function PointPickerMap({ value, onChange, height = 260 }: PointPickerMapProps) {
  const center = value ?? CLUJ_CENTER

  return (
    <Box sx={{ width: '100%', height, borderRadius: 1, overflow: 'hidden', border: '1px solid', borderColor: 'divider' }}>
      <Map
        mapboxAccessToken={config.mapboxToken}
        initialViewState={{
          latitude: center.lat,
          longitude: center.lon,
          zoom: 11,
        }}
        mapStyle="mapbox://styles/mapbox/streets-v12"
        style={{ width: '100%', height: '100%' }}
        onClick={(event) => onChange({ lat: event.lngLat.lat, lon: event.lngLat.lng })}
      >
        {value && (
          <Marker longitude={value.lon} latitude={value.lat} anchor="bottom">
            <PlaceIcon color="error" fontSize="large" />
          </Marker>
        )}
      </Map>
    </Box>
  )
}
