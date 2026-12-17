import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import { lazy, Suspense } from 'react'
import type { LatLon, TrackPoint } from '../../contracts/api'
import { config } from '../../config'

/** One truck marker on the map. */
export interface MapTruck {
  /** Vehicle id; also the key of the marker and the value passed to `onSelectTruck`. */
  id: string
  /** Text shown next to the marker when it is hovered or selected, normally the licence plate. */
  label: string
  /** True when the truck is not on a ride; picks the "free" symbol instead of the "on a ride" one. */
  free: boolean
  /** Where to draw the marker. */
  position: LatLon
  /** True when the live signal is lost (no update for 10 s); the marker is dimmed and labelled "no signal". */
  stale?: boolean
}

/**
 * Props of {@link MapCanvas}. Only the data that is passed is drawn: a route, a driven track, truck
 * markers, or any combination.
 */
export interface MapCanvasProps {
  /** Truck markers to draw. Default: none. */
  trucks?: MapTruck[]
  /** Planned route, drawn as a blue line with start and end markers. Ignored when `track` has two or more points. */
  route?: LatLon[]
  /** Recorded driven path, drawn as a green line; replaces `route` when it has two or more points. */
  track?: TrackPoint[]
  /** Id of the highlighted truck (thicker blue border, label always shown); the camera follows it when locked. */
  selectedVehicleId?: string | null
  /** When true the camera flies to the selected truck on every position change and the initial fit is skipped. */
  cameraLocked?: boolean
  /** Called with the vehicle id when a truck marker is clicked. */
  onSelectTruck?: (vehicleId: string) => void
  /** Called when the user starts dragging the map; callers use it to release the camera lock. */
  onDragStart?: () => void
  /** CSS height of the map container (number = px). Default `100%`. */
  height?: number | string
}

// Code-split: the heavy mapbox-gl bundle is fetched on first render of a configured map.
const MapCanvasImpl = lazy(() => import('./MapCanvasImpl'))

/**
 * Map entry point. Lazily loads the Mapbox implementation only when a map will actually be
 * displayed. Without a configured `MAPBOX_TOKEN` it renders an info alert instead of a map; while
 * the bundle loads it renders an empty placeholder.
 *
 * @param props see {@link MapCanvasProps}.
 * @returns the map, the placeholder, or the missing-token alert.
 */
export function MapCanvas(props: MapCanvasProps) {
  const height = props.height ?? '100%'
  if (!config.mapboxToken) {
    return (
      <Box sx={{ height, minHeight: 240, display: 'flex', alignItems: 'center', justifyContent: 'center', p: 2, bgcolor: 'background.default', borderRadius: 'inherit' }}>
        <Alert severity="info">Add a Mapbox public token to MAPBOX_TOKEN to display the map.</Alert>
      </Box>
    )
  }
  return (
    <Suspense fallback={<Box sx={{ height, minHeight: 240, bgcolor: 'background.default', borderRadius: 'inherit' }} aria-label="Loading map" />}>
      <MapCanvasImpl {...props} />
    </Suspense>
  )
}

