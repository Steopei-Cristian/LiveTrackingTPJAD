import GpsFixedRoundedIcon from '@mui/icons-material/GpsFixedRounded'
import LockOpenRoundedIcon from '@mui/icons-material/LockOpenRounded'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import { useState } from 'react'
import { KmScale } from '../../components/KmScale'
import type { RideResponse } from '../../contracts/api'
import { color, shadow } from '../../theme/tokens'
import { metresAlongRoute } from '../map/coordinates'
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
            startIcon={cameraLocked ? <LockOpenRoundedIcon /> : <GpsFixedRoundedIcon />}
            onClick={() => setCameraLocked(!cameraLocked)}
            sx={{ boxShadow: shadow.raised }}
          >
            {cameraLocked ? 'Unlock' : 'Follow truck'}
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
      {inProgress && (
        <Paper sx={{ position: 'absolute', left: 12, bottom: 36, width: 'min(320px, calc(100% - 24px))', p: 1.75, border: `1px solid ${color.hairline}`, boxShadow: shadow.floating }}>
          <KmScale doneKm={current ? metresAlongRoute(ride.route, current) / 1000 : 0} totalKm={ride.distanceM / 1000} />
        </Paper>
      )}
    </Box>
  )
}
