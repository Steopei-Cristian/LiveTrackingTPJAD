import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import { lazy, Suspense } from 'react'
import type { LatLon, TrackPoint } from '../../contracts/api'
import { config } from '../../config'

export interface MapTruck {
  id: string
  label: string
  free: boolean
  position: LatLon
  heading?: number
  stale?: boolean
}

export interface MapCanvasProps {
  trucks?: MapTruck[]
  route?: LatLon[]
  track?: TrackPoint[]
  selectedVehicleId?: string | null
  cameraLocked?: boolean
  onSelectTruck?: (vehicleId: string) => void
  onDragStart?: () => void
  height?: number | string
}

const MapCanvasImpl = lazy(() => import('./MapCanvasImpl'))

/** Load the Mapbox bundle only when a configured map will actually be displayed. */
export function MapCanvas(props: MapCanvasProps) {
  const height = props.height ?? '100%'
  if (!config.mapboxToken) {
    return (
      <Box sx={{ height, display: 'flex', alignItems: 'center', p: 2, bgcolor: 'action.hover' }}>
        <Alert severity="info">Add a Mapbox public token to MAPBOX_TOKEN to display the map.</Alert>
      </Box>
    )
  }
  return (
    <Suspense fallback={<Box sx={{ height, minHeight: 240, bgcolor: 'action.hover' }} aria-label="Loading map" />}>
      <MapCanvasImpl {...props} />
    </Suspense>
  )
}

