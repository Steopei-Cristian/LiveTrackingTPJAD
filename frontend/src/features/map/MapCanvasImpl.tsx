import Box from '@mui/material/Box'
import { type MouseEvent, useEffect, useMemo, useRef } from 'react'
import Map, { Layer, Marker, NavigationControl, Source, type MapRef } from 'react-map-gl/mapbox'
import { FleetSymbol } from '../../components/FleetSymbol'
import { fleetStateOf } from '../../components/fleetState'
import { config } from '../../config'
import { color, motion, radius, shadow } from '../../theme/tokens'
import type { MapCanvasProps, MapTruck } from './MapCanvas'
import { MAP_STYLE } from './mapStyle'
import { RouteEndpoints } from './RouteEndpoints'
import { routeBounds, toMapCoordinate } from './coordinates'
import 'mapbox-gl/dist/mapbox-gl.css'

const FIT_PADDING = 56
/** The driven path, distinct from the planned blue route. */
const DRIVEN_COLOR = '#0A9A78'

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
    <Box sx={{ height, minHeight: 240, position: 'relative', overflow: 'hidden', borderRadius: 'inherit' }}>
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
              paint={{ 'line-color': '#ffffff', 'line-width': 9, 'line-emissive-strength': 1 }}
            />
            <Layer
              id="ride-path-line"
              type="line"
              layout={{ 'line-join': 'round', 'line-cap': 'round' }}
              paint={{ 'line-color': track.length > 1 ? DRIVEN_COLOR : color.blue, 'line-width': 5, 'line-emissive-strength': 1 }}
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
  const state = fleetStateOf(truck.free, stale)
  return (
    <Marker longitude={truck.position.lon} latitude={truck.position.lat} anchor="center" style={{ zIndex: selected ? 2 : 1 }}>
      <Box
        component="button"
        type="button"
        aria-label={truck.label}
        title={`${truck.label}${stale ? ' (no recent position)' : truck.free ? ' (free)' : ' (on a ride)'}`}
        onClick={(event: MouseEvent) => { event.stopPropagation(); onSelect?.(truck.id) }}
        sx={{
          display: 'inline-flex',
          alignItems: 'center',
          height: 28,
          px: '6px',
          border: `${selected ? 2 : 1}px solid ${selected ? color.blue : color.hairlineStrong}`,
          borderRadius: `${radius.pill}px`,
          bgcolor: color.paper,
          color: color.ink,
          font: 'inherit',
          fontSize: '0.75rem',
          fontWeight: 700,
          fontVariantNumeric: 'tabular-nums',
          whiteSpace: 'nowrap',
          cursor: 'pointer',
          opacity: stale ? 0.75 : 1,
          boxShadow: selected ? shadow.floating : shadow.raised,
          transition: `box-shadow ${motion.base}ms ${motion.ease}, border-color ${motion.base}ms ${motion.ease}`,
          '& .truck-label': {
            maxWidth: selected ? 120 : 0,
            ml: selected ? 0.75 : 0,
            pr: selected ? 0.5 : 0,
            overflow: 'hidden',
            transition: `max-width ${motion.base}ms ${motion.ease}, margin ${motion.base}ms ${motion.ease}, padding ${motion.base}ms ${motion.ease}`,
          },
          '&:hover .truck-label, &:focus-visible .truck-label': { maxWidth: 120, ml: 0.75, pr: 0.5 },
        }}
      >
        <FleetSymbol state={state} size={14} title="" />
        <span className="truck-label">{truck.label}</span>
      </Box>
    </Marker>
  )
}
