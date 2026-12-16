import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import { useState } from 'react'
import type { RideResponse } from '../../contracts/api'
import { MapCanvas, type MapTruck } from '../map/MapCanvas'
import { useLiveConnection } from './useLiveConnection'
import { useLivePositions } from './useLivePositions'

/**
 * Map of one ride: its route with start and end marked and, while it is in progress, its truck
 * moving live. The camera follows the truck until the driver drags the map or presses Unlock.
 */
export function RideLiveMap({ ride }: { ride: RideResponse }) {
  const liveState = useLiveConnection()
  const positions = useLivePositions()
  const [cameraLocked, setCameraLocked] = useState(true)
  const current = ride.vehicleId ? positions.get(ride.vehicleId) : undefined
  const markerPoint = current ?? ride.route[0]
  const inProgress = ride.status === 'IN_PROGRESS'
  const truckId = ride.vehicleId ?? ride.id
  const trucks: MapTruck[] = markerPoint && inProgress
    ? [{
        id: truckId,
        label: 'Your truck',
        free: false,
        position: markerPoint,
        stale: !current || current.stale,
      }]
    : []
  const following = inProgress && cameraLocked

  return (
    <Box sx={{ height: '100%', minHeight: 360, display: 'flex', flexDirection: 'column' }}>
      <Box sx={{ p: 1, display: 'flex', alignItems: 'center', gap: 1 }}>
        <Chip size="small" label={ride.status.replace('_', ' ')} />
        {inProgress && liveState !== 'connected' && (
          <Alert severity="info" sx={{ py: 0 }}>Live connection reconnecting…</Alert>
        )}
        {inProgress && (
          <Button size="small" sx={{ ml: 'auto' }} onClick={() => setCameraLocked(!cameraLocked)}>
            {cameraLocked ? 'Unlock' : 'Follow truck'}
          </Button>
        )}
      </Box>
      <MapCanvas
        route={ride.route}
        trucks={trucks}
        selectedVehicleId={inProgress ? truckId : null}
        cameraLocked={following}
        onSelectTruck={() => setCameraLocked(true)}
        onDragStart={() => setCameraLocked(false)}
        height="100%"
      />
    </Box>
  )
}
