import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import type { RideResponse } from '../../contracts/api'
import { MapCanvas, type MapTruck } from '../map/MapCanvas'
import { useLiveConnection } from './useLiveConnection'
import { useLivePositions } from './useLivePositions'

/**
 * Map of one ride: its route and, while it is in progress, its truck moving live.
 * Used by the driver's current-ride page. Stub until track B, plan B3 builds it.
 */
export function RideLiveMap({ ride }: { ride: RideResponse }) {
  const liveState = useLiveConnection()
  const positions = useLivePositions()
  const current = ride.vehicleId ? positions.get(ride.vehicleId) : undefined
  const markerPoint = current ?? ride.route[0]
  const trucks: MapTruck[] = markerPoint && ride.status === 'IN_PROGRESS'
    ? [{
        id: ride.vehicleId ?? ride.id,
        label: 'Your truck',
        free: false,
        position: markerPoint,
        heading: current?.heading,
        stale: !current || current.stale,
      }]
    : []

  return (
    <Box sx={{ height: '100%', minHeight: 360, display: 'flex', flexDirection: 'column' }}>
      <Box sx={{ p: 1, display: 'flex', alignItems: 'center', gap: 1 }}>
        <Chip size="small" label={ride.status.replace('_', ' ')} />
        {ride.status === 'IN_PROGRESS' && liveState !== 'connected' && (
          <Alert severity="info" sx={{ py: 0 }}>Live connection reconnecting…</Alert>
        )}
      </Box>
      <MapCanvas route={ride.route} trucks={trucks} height="100%" />
    </Box>
  )
}
