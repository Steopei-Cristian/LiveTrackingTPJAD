import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import type { RideResponse } from '../../contracts/api'
import { formatDateTime } from '../../lib/dates'
import { plural } from '../../lib/plural'
import { color } from '../../theme/tokens'
import { RideTrackView } from './RideTrackView'

interface RideHistoryProps {
  rides: RideResponse[]
  loading: boolean
  error: unknown
  /** Extra text after the date and distance, such as the truck and driver. */
  describe?: (ride: RideResponse) => string | undefined
}

/** List of completed rides; selecting one draws its planned route and the path that was driven. */
export function RideHistory({ rides, loading, error, describe }: RideHistoryProps) {
  const [selectedId, setSelectedId] = useState<string | null>(null)
  // The newest ride is shown until the driver picks another, so the map never sits empty.
  const selected = rides.find((ride) => ride.id === selectedId) ?? rides[0]

  if (loading) return <Box sx={{ p: 4, display: 'flex', justifyContent: 'center' }}><CircularProgress aria-label="Loading ride history" /></Box>

  return (
    <Box
      sx={{
        height: '100%',
        minHeight: 560,
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', md: '360px minmax(0, 1fr)' },
        gap: 2,
        p: 2,
      }}
    >
      <Paper variant="outlined" sx={{ p: 2, minHeight: 0, overflow: 'auto' }}>
        <Typography variant="h5" component="h1">History</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 0.25, mb: 2 }}>
          {rides.length > 0 ? `${plural(rides.length, 'completed ride')}, newest first` : 'Your completed rides'}
        </Typography>
        {error != null && <Alert severity="error">{error instanceof Error ? error.message : 'Ride history could not be loaded.'}</Alert>}
        {error == null && rides.length === 0 && (
          <Box sx={{ py: 2 }}>
            <Typography sx={{ fontWeight: 600 }}>No completed rides yet.</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>Finished rides and the path you drove appear here.</Typography>
          </Box>
        )}
        {rides.length > 0 && (
          <List aria-label="Completed rides" disablePadding sx={{ display: 'flex', flexDirection: 'column', gap: 0.5 }}>
            {rides.map((ride) => (
              <ListItemButton
                key={ride.id}
                selected={ride.id === selected?.id}
                onClick={() => setSelectedId(ride.id)}
                sx={{ display: 'block', py: 1.25 }}
              >
                <Typography sx={{ fontWeight: 600 }}>{`${ride.origin.label} → ${ride.destination.label}`}</Typography>
                <Typography variant="caption" component="p" sx={{ mt: 0.25 }}>
                  {[
                    formatDateTime(ride.completedAt ?? ride.createdAt),
                    `${(ride.distanceM / 1000).toFixed(1)} km`,
                    describe?.(ride),
                  ].filter(Boolean).join(' · ')}
                </Typography>
              </ListItemButton>
            ))}
          </List>
        )}
      </Paper>

      <Paper variant="outlined" sx={{ p: 2, minHeight: 420, display: 'flex', flexDirection: 'column' }}>
        {selected ? (
          <>
            <Box sx={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', gap: 2, flexWrap: 'wrap', mb: 1.5 }}>
              <Typography variant="h6" component="h2">{selected.origin.label} → {selected.destination.label}</Typography>
              <Box sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.75 }}>
                <Box aria-hidden sx={{ width: 18, height: 4, borderRadius: '2px', bgcolor: '#0A9A78' }} />
                <Typography variant="caption">Driven path</Typography>
              </Box>
            </Box>
            <Box sx={{ flex: 1, minHeight: 360, borderRadius: '12px', overflow: 'hidden', border: `1px solid ${color.hairline}` }}>
              <RideTrackView key={selected.id} ride={selected} height="100%" />
            </Box>
          </>
        ) : (
          <Box sx={{ flex: 1, display: 'grid', placeItems: 'center', textAlign: 'center', bgcolor: 'background.default', borderRadius: '12px' }}>
            <Box>
              <Typography sx={{ fontWeight: 600 }}>Select a ride</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>Its planned route and the path that was driven are drawn here.</Typography>
            </Box>
          </Box>
        )}
      </Paper>
    </Box>
  )
}
