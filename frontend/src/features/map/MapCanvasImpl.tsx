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

// Pixel padding around the line when fitting the camera to it.
const FIT_PADDING = 56

/**
 * Mapbox GL implementation behind `MapCanvas` (loaded lazily, default export).
 *
 * What is drawn: the line (the planned route in blue, or, when a driven track with two or more
 * points is given, the track in green, both over a white casing); a start and an end marker at the
 * first and last points of that line; and one marker per truck, the selected one emphasised.
 *
 * Camera: on first render and whenever the line changes, the map fits the line's bounds (padding 56 px,
 * max zoom 14, no animation) unless the camera is locked. While `cameraLocked` is true it flies to the
 * selected truck (500 ms) on each position change; dragging the map calls `onDragStart` so the owner
 * can release the lock. Unlocking leaves the view where it is. With no line, the map centres on the
 * first point or on Cluj-Napoca.
 *
 * @param props see `MapCanvasProps`.
 * @returns the map container.
 */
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
  // A recorded track, when present, replaces the planned route.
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
        <NavigationControl position="bottom-right" />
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
              paint={{ 'line-color': track.length > 1 ? color.driven : color.blue, 'line-width': 5, 'line-emissive-strength': 1 }}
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

// One clickable truck pill on the map; the label expands on hover, focus or selection.
function TruckMarker({ truck, selected, onSelect }: { truck: MapTruck; selected: boolean; onSelect?: (vehicleId: string) => void }) {
  const stale = truck.stale ?? false
  const state = fleetStateOf(truck.free, stale)
  return (
    <Marker longitude={truck.position.lon} latitude={truck.position.lat} anchor="center" style={{ zIndex: selected ? 2 : 1 }}>
      <Box
        component="button"
        type="button"
        aria-label={truck.label}
        title={`${truck.label}${stale ? ' (no signal)' : truck.free ? ' (free)' : ' (on a ride)'}`}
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
