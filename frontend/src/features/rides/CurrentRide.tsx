import PlayArrowRoundedIcon from '@mui/icons-material/PlayArrowRounded'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import { RideStatusChip } from '../../components/RideStatusChip'
import { color } from '../../theme/tokens'
import { KmScale } from '../../components/KmScale'
import type { RideResponse } from '../../contracts/api'
import { RideLiveMap } from '../live/RideLiveMap'
import { useLivePositions } from '../live/useLivePositions'
import { metresAlongRoute } from '../map/coordinates'
import { MapCanvas } from '../map/MapCanvas'
import { useCurrentRide, useStartRide } from './ridesApi'

/**
 * The driver's one job right now: where to go, how far, and the single action that moves it on.
 * Loads the ride with `useCurrentRide` (polled every 5 s). A planned ride shows a Start ride button;
 * an in-progress ride shows live progress and the live map. Takes no props.
 *
 * @returns the ride panel and map, or the loading, error and "No ride assigned" states.
 */
export function CurrentRide() {
  const currentRide = useCurrentRide()
  const startRide = useStartRide()

  const ride = currentRide.data

  return (
    <Box
      sx={{
        height: '100%',
        minHeight: 560,
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', md: '360px minmax(0, 1fr)' },
        gridTemplateRows: { xs: 'auto minmax(360px, 1fr)', md: '1fr' },
        gap: 2,
        p: 2,
      }}
    >
      <Paper variant="outlined" sx={{ p: 2.5, display: 'flex', flexDirection: 'column', gap: 2, minHeight: 0, overflow: 'auto' }}>
        <Typography variant="h5" component="h1">
          Current ride
        </Typography>

        {currentRide.isPending ? (
          <CircularProgress aria-label="Loading current ride" />
        ) : currentRide.error ? (
          <Alert severity="error">{currentRide.error.message}</Alert>
        ) : !ride ? (
          <Box sx={{ py: 2 }}>
            <Typography sx={{ fontWeight: 600 }}>No ride assigned.</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
              When the dispatcher assigns you a ride, its route appears here.
            </Typography>
          </Box>
        ) : (
          <>
            {startRide.error && <Alert severity="error">{startRide.error.message}</Alert>}
            <Box>
              <RideStatusChip status={ride.status} />
            </Box>
            <Box component="ol" sx={{ listStyle: 'none', m: 0, p: 0, position: 'relative' }} aria-label="Route">
              <Box aria-hidden sx={{ position: 'absolute', left: 6, top: 18, bottom: 18, borderLeft: `2px dotted ${color.hairlineStrong}` }} />
              <RouteStop kind="start" label="From" place={ride.origin.label} />
              <RouteStop kind="end" label="To" place={ride.destination.label} />
            </Box>
            <Box sx={{ display: 'flex', gap: 3, pt: 2, borderTop: `1px solid ${color.hairline}` }}>
              <Box>
                <Typography variant="caption" component="p">Distance</Typography>
                <Typography sx={{ fontWeight: 700, fontSize: '1.25rem' }}>{(ride.distanceM / 1000).toFixed(1)} km</Typography>
              </Box>
              <Box>
                <Typography variant="caption" component="p">Planned time</Typography>
                <Typography sx={{ fontWeight: 700, fontSize: '1.25rem' }}>{Math.max(1, Math.round(ride.durationS / 60))} min</Typography>
              </Box>
            </Box>

            {ride.status === 'IN_PROGRESS' && <LiveProgress ride={ride} />}

            {ride.status === 'PLANNED' && (
              <Button
                variant="contained"
                size="large"
                startIcon={<PlayArrowRoundedIcon />}
                onClick={() => startRide.mutate(ride.id)}
                disabled={startRide.isPending}
                sx={{ mt: 'auto' }}
              >
                Start ride
              </Button>
            )}
          </>
        )}
      </Paper>

      <Box sx={{ minHeight: 360, borderRadius: '16px', overflow: 'hidden', border: `1px solid ${color.hairline}`, bgcolor: 'background.paper' }}>
        {ride ? (
          <RideLiveMap ride={ride} />
        ) : (
          <MapCanvas height="100%" />
        )}
      </Box>
    </Box>
  )
}

// One stop (start or end) in the route list, with its dot marker.
function RouteStop({ kind, label, place }: { kind: 'start' | 'end'; label: string; place: string }) {
  return (
    <Box component="li" sx={{ display: 'flex', gap: 1.5, alignItems: 'flex-start', py: 0.75, position: 'relative' }}>
      <Box
        aria-hidden
        sx={{
          width: 14,
          height: 14,
          mt: 0.5,
          flexShrink: 0,
          borderRadius: '50%',
          ...(kind === 'start' ? { border: `3px solid ${color.blue}`, bgcolor: color.paper } : { bgcolor: color.ink, boxShadow: `0 0 0 3px ${color.paper}` }),
        }}
      />
      <Box sx={{ minWidth: 0 }}>
        <Typography variant="caption" component="p">{label}</Typography>
        <Typography sx={{ fontWeight: 600, fontSize: '1.0625rem', lineHeight: 1.3 }}>{place}</Typography>
      </Box>
    </Box>
  )
}

/** Where the truck is along the route, in the panel the driver reads first. */
function LiveProgress({ ride }: { ride: RideResponse }) {
  const positions = useLivePositions()
  const position = ride.vehicleId ? positions.get(ride.vehicleId) : undefined
  const totalKm = ride.distanceM / 1000
  const doneKm = position ? metresAlongRoute(ride.route, position) / 1000 : 0
  // Time left is the planned duration scaled by the share of the route still ahead; it is an estimate, not a live ETA.
  const minutesLeft = totalKm > 0 ? Math.max(0, Math.round((ride.durationS / 60) * (1 - doneKm / totalKm))) : 0
  return (
    <Box sx={{ pt: 2, borderTop: `1px solid ${color.hairline}` }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', mb: 1.25 }}>
        <Typography variant="subtitle2" component="h2">Progress</Typography>
        <Typography variant="body2" color="text.secondary">about {minutesLeft} min left</Typography>
      </Box>
      <KmScale doneKm={doneKm} totalKm={totalKm} />
    </Box>
  )
}
