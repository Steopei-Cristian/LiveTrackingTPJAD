import GpsFixedRoundedIcon from '@mui/icons-material/GpsFixedRounded'
import GpsNotFixedRoundedIcon from '@mui/icons-material/GpsNotFixedRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import { useState } from 'react'
import type { RideResponse } from '../../contracts/api'
import { color, shadow } from '../../theme/tokens'
import { MapCanvas, type MapTruck } from '../map/MapCanvas'
import { useLiveConnection } from './useLiveConnection'
import { useLivePositions } from './useLivePositions'

/**
 * Map of one ride: its route with start and end marked and, while it is in progress, its truck
 * moving live. The camera follows the truck until the driver drags the map or presses Stop following.
 * While the live connection is not `connected` a "reconnecting" badge is shown. Before the first live
 * position arrives the truck is drawn at the route start, flagged stale.
 *
 * @param props the component props, `ride`: the ride to display; its `route`, `status` and `vehicleId` drive the map.
 * @returns the map with its overlay controls.
 */
export function RideLiveMap({ ride }: {
  /** The ride to display. */
  ride: RideResponse
}) {
  const liveState = useLiveConnection()
  const positions = useLivePositions()
  const [cameraLocked, setCameraLocked] = useState(true)
  // Prefer the live position; before the first message arrives the truck sits at the route start.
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
    <Box sx={{ height: '100%', minHeight: 360, position: 'relative' }}>
      <MapCanvas
        route={ride.route}
        trucks={trucks}
        selectedVehicleId={inProgress ? truckId : null}
        cameraLocked={following}
        onSelectTruck={() => setCameraLocked(true)}
        onDragStart={() => setCameraLocked(false)}
        height="100%"
      />
      {inProgress && (
        <Box sx={{ position: 'absolute', top: 12, left: 12, display: 'flex', gap: 1, alignItems: 'center', flexWrap: 'wrap' }}>
          <Button
            size="small"
            variant="outlined"
            startIcon={cameraLocked ? <GpsNotFixedRoundedIcon /> : <GpsFixedRoundedIcon />}
            onClick={() => setCameraLocked(!cameraLocked)}
            sx={{ boxShadow: shadow.raised }}
          >
            {cameraLocked ? 'Stop following' : 'Follow truck'}
          </Button>
          {liveState !== 'connected' && (
            <Box
              role="status"
              sx={{ px: 1.5, height: 30, display: 'inline-flex', alignItems: 'center', borderRadius: 999, bgcolor: color.warningSoft, color: color.warning, fontSize: '0.8125rem', fontWeight: 600, boxShadow: shadow.raised }}
            >
              Live connection reconnecting…
            </Box>
          )}
        </Box>
      )}
    </Box>
  )
}
