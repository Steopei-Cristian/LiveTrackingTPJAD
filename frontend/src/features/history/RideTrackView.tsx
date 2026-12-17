import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import CircularProgress from '@mui/material/CircularProgress'
import type { RideResponse } from '../../contracts/api'
import { MapCanvas } from '../map/MapCanvas'
import { useRideTrack } from './historyApi'

/** Notices float over the map's top-left corner instead of pushing it down. */
const noticeSx = { position: 'absolute', top: 12, left: 12, right: 60, zIndex: 1, boxShadow: '0 2px 6px rgba(14, 34, 51, 0.08)' } as const

/** A completed ride's planned route and the path that was driven, with start and end marked. */
export function RideTrackView({ ride, height = 480 }: { ride: RideResponse; height?: number | string }) {
  const track = useRideTrack(ride.id)
  return (
    <Box sx={{ position: 'relative', height }}>
      {track.isLoading && <CircularProgress aria-label="Loading driven path" sx={{ position: 'absolute', top: 12, left: 12, zIndex: 1 }} />}
      {track.isError && <Alert severity="error" sx={noticeSx}>{track.error instanceof Error ? track.error.message : 'The driven path could not be loaded.'}</Alert>}
      {!track.isLoading && !track.isError && track.data?.points.length === 0 && (
        <Alert severity="info" sx={noticeSx}>No GPS points were recorded for this ride.</Alert>
      )}
      <MapCanvas route={ride.route} track={track.data?.points ?? []} height={height} />
    </Box>
  )
}
