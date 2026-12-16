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
import { MapCanvas } from '../map/MapCanvas'
import { useRideTrack } from './historyApi'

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
  const track = useRideTrack(selected ? selected.id : null)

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
              {track.isLoading && <CircularProgress aria-label="Loading driven path" />}
              {track.isError && <Alert severity="error" sx={{ mb: 1 }}>{track.error instanceof Error ? track.error.message : 'The driven path could not be loaded.'}</Alert>}
              {!track.isLoading && !track.isError && track.data?.points.length === 0 && (
                <Alert severity="info" sx={{ mb: 1 }}>No GPS points were recorded for this ride.</Alert>
              )}
              <MapCanvas route={selected.route} track={track.data?.points ?? []} height={480} />
            </Box>
          )}
        </Stack>
      )}
    </Box>
  )
}
