import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import type { RideStatus } from '../../contracts/api'
import { RideLiveMap } from '../live/RideLiveMap'
import { useCurrentRide, useStartRide } from './ridesApi'

const STATUS_LABELS: Record<RideStatus, string> = {
  PLANNED: 'Planned',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
}

export function CurrentRide() {
  const currentRide = useCurrentRide()
  const startRide = useStartRide()

  const ride = currentRide.data

  return (
    <Box sx={{ p: 3, height: '100%', display: 'flex', flexDirection: 'column', gap: 2 }}>
      <Typography variant="h5" component="h1">
        Current ride
      </Typography>

      {currentRide.isPending ? (
        <CircularProgress />
      ) : currentRide.error ? (
        <Alert severity="error">{currentRide.error.message}</Alert>
      ) : !ride ? (
        <Typography color="text.secondary">No ride assigned.</Typography>
      ) : (
        <>
          {startRide.error && <Alert severity="error">{startRide.error.message}</Alert>}

          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            spacing={2}
            sx={{ alignItems: { sm: 'center' }, justifyContent: 'space-between' }}
          >
            <Stack spacing={0.5}>
              <Typography variant="subtitle1">
                {ride.origin.label} → {ride.destination.label}
              </Typography>
              <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
                <Chip size="small" label={STATUS_LABELS[ride.status]} />
                <Typography variant="body2" color="text.secondary">
                  {(ride.distanceM / 1000).toFixed(1)} km
                </Typography>
              </Stack>
            </Stack>

            {ride.status === 'PLANNED' && (
              <Button
                variant="contained"
                onClick={() => startRide.mutate(ride.id)}
                disabled={startRide.isPending}
              >
                Start ride
              </Button>
            )}
          </Stack>

          <Box sx={{ flex: 1, minHeight: 300 }}>
            <RideLiveMap ride={ride} />
          </Box>
        </>
      )}
    </Box>
  )
}
