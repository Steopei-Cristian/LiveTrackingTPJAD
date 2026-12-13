import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import type { RideResponse } from '../../contracts/api'

/**
 * Map of one ride: its route and, while it is in progress, its truck moving live.
 * Used by the driver's current-ride page. Stub until track B, plan B3 builds it.
 */
export function RideLiveMap({ ride }: { ride: RideResponse }) {
  return (
    <Box sx={{ p: 2, border: '1px dashed', borderColor: 'divider', height: '100%' }}>
      <Typography color="text.secondary">
        Map of {ride.origin.label} to {ride.destination.label}. Not built yet. Owner: track B, plan B3.
      </Typography>
    </Box>
  )
}
