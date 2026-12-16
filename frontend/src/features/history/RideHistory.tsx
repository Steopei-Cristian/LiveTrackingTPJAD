import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import type { RideResponse } from '../../contracts/api'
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
  const selected = rides.find((ride) => ride.id === selectedId)

  if (loading) return <Box sx={{ p: 4, display: 'flex', justifyContent: 'center' }}><CircularProgress aria-label="Loading ride history" /></Box>

  return (
    <Box sx={{ p: { xs: 2, md: 3 } }}>
      <Typography variant="h4" component="h1" gutterBottom>History</Typography>
      {error != null && <Alert severity="error">{error instanceof Error ? error.message : 'Ride history could not be loaded.'}</Alert>}
      {error == null && rides.length === 0 && <Typography color="text.secondary">No completed rides yet.</Typography>}
      {rides.length > 0 && (
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ minHeight: 560 }}>
          <Box sx={{ width: { md: 340 }, flexShrink: 0 }}>
            <List aria-label="Completed rides">
              {rides.map((ride) => (
                <ListItemButton key={ride.id} selected={ride.id === selectedId} onClick={() => setSelectedId(ride.id)}>
                  <ListItemText
                    primary={`${ride.origin.label} → ${ride.destination.label}`}
                    secondary={[
                      new Date(ride.completedAt ?? ride.createdAt).toLocaleString(),
                      `${(ride.distanceM / 1000).toFixed(1)} km`,
                      describe?.(ride),
                    ].filter(Boolean).join(' · ')}
                  />
                </ListItemButton>
              ))}
            </List>
          </Box>
          {selected && (
            <Box sx={{ flex: 1, minWidth: 0, minHeight: 420 }}>
              <Typography variant="h6" gutterBottom>{selected.origin.label} → {selected.destination.label}</Typography>
              <RideTrackView key={selected.id} ride={selected} />
            </Box>
          )}
        </Stack>
      )}
    </Box>
  )
}
