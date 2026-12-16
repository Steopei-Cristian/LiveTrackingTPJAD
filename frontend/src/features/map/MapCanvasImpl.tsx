import LocalShippingIcon from '@mui/icons-material/LocalShipping'
import Box from '@mui/material/Box'
import { useEffect, useMemo, useRef } from 'react'
import Map, { Layer, Marker, NavigationControl, Source, type MapRef } from 'react-map-gl/mapbox'
import { config } from '../../config'
import type { MapCanvasProps, MapTruck } from './MapCanvas'
import { MAP_STYLE } from './mapStyle'
import { RouteEndpoints } from './RouteEndpoints'
import { routeBounds, toMapCoordinate } from './coordinates'
import 'mapbox-gl/dist/mapbox-gl.css'

const FIT_PADDING = 48

export default function MapCanvasImpl({
  trucks = [],
  route = [],
  track = [],
  selectedVehicleId,
  cameraLocked = false,
  onSelectTruck,
  onDragStart,
  height = '100%',
}: MapCanvasProps) {
  const mapRef = useRef<MapRef>(null)
  const selectedTruck = trucks.find((truck) => truck.id === selectedVehicleId)
  const selectedLat = selectedTruck?.position.lat
  const selectedLon = selectedTruck?.position.lon
  const allLinePoints = track.length > 1 ? track : route
  const bounds = useMemo(() => routeBounds(allLinePoints), [allLinePoints])
  const lineData = useMemo(() => {
    if (allLinePoints.length < 2) return null
    return {
      type: 'Feature' as const,
      properties: {},
      geometry: {
        type: 'LineString' as const,
        coordinates: allLinePoints.map(toMapCoordinate),
      },
    }
  }, [allLinePoints])

  // Fit the line when it changes, not when the lock is released, so unlocking leaves the view where it is.
  const cameraLockedRef = useRef(cameraLocked)
  useEffect(() => {
    cameraLockedRef.current = cameraLocked
  }, [cameraLocked])
  useEffect(() => {
    if (!mapRef.current || !bounds || cameraLockedRef.current) return
    mapRef.current.fitBounds(bounds, { padding: FIT_PADDING, duration: 0, maxZoom: 14 })
  }, [bounds])

  useEffect(() => {
    if (!mapRef.current || !cameraLocked || selectedLat === undefined || selectedLon === undefined) return
    mapRef.current.flyTo({ center: [selectedLon, selectedLat], duration: 500 })
  }, [cameraLocked, selectedLat, selectedLon])

  const firstPoint = route[0] ?? track[0]
  const start = allLinePoints.length > 1 ? allLinePoints[0] : undefined
  const end = allLinePoints.length > 1 ? allLinePoints[allLinePoints.length - 1] : undefined
  return (
    <Box sx={{ height, minHeight: 240, position: 'relative', overflow: 'hidden', borderRadius: 1 }}>
      <Map
        ref={mapRef}
        mapboxAccessToken={config.mapboxToken}
        mapStyle={MAP_STYLE}
        initialViewState={bounds
          ? { bounds, fitBoundsOptions: { padding: FIT_PADDING, maxZoom: 14 } }
          : { longitude: firstPoint?.lon ?? 23.6236, latitude: firstPoint?.lat ?? 46.7712, zoom: firstPoint ? 12 : 10 }}
        onDragStart={onDragStart}
        style={{ width: '100%', height: '100%' }}
      >
        <NavigationControl position="top-right" />
        {lineData && (
          <Source id="ride-path" type="geojson" data={lineData}>
            <Layer
              id="ride-path-casing"
              type="line"
              layout={{ 'line-join': 'round', 'line-cap': 'round' }}
              paint={{ 'line-color': '#ffffff', 'line-width': 8, 'line-emissive-strength': 1 }}
            />
            <Layer
              id="ride-path-line"
              type="line"
              layout={{ 'line-join': 'round', 'line-cap': 'round' }}
              paint={{ 'line-color': track.length > 1 ? '#7b1fa2' : '#1976d2', 'line-width': 5, 'line-emissive-strength': 1 }}
            />
          </Source>
        )}
        {start && end && <RouteEndpoints start={start} end={end} />}
        {trucks.map((truck) => (
          <TruckMarker
            key={truck.id}
            truck={truck}
            selected={truck.id === selectedVehicleId}
            onSelect={onSelectTruck}
          />
        ))}
      </Map>
    </Box>
  )
}

function TruckMarker({ truck, selected, onSelect }: { truck: MapTruck; selected: boolean; onSelect?: (vehicleId: string) => void }) {
  const stale = truck.stale ?? false
  const color = stale ? '#757575' : truck.free ? '#2e7d32' : '#d32f2f'
  return (
    <Marker longitude={truck.position.lon} latitude={truck.position.lat} anchor="center">
      <button
        type="button"
        aria-label={truck.label}
        title={`${truck.label}${stale ? ' (no recent position)' : truck.free ? ' (free)' : ' (on a ride)'}`}
        onClick={(event) => { event.stopPropagation(); onSelect?.(truck.id) }}
        style={{ border: selected ? '2px solid #111' : '1px solid white', borderRadius: 18, padding: 5, background: color, color: 'white', cursor: 'pointer', display: 'flex', opacity: stale ? 0.65 : 1 }}
      >
        <LocalShippingIcon sx={{ fontSize: 24 }} />
      </button>
    </Marker>
  )
}
