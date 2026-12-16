import Alert from '@mui/material/Alert'
import CircularProgress from '@mui/material/CircularProgress'
import type { RideResponse } from '../../contracts/api'
import { MapCanvas } from '../map/MapCanvas'
import { useRideTrack } from './historyApi'

/** A completed ride's planned route and the path that was driven, with start and end marked. */
export function RideTrackView({ ride, height = 480 }: { ride: RideResponse; height?: number }) {
  const track = useRideTrack(ride.id)
  return (
    <>
      {track.isLoading && <CircularProgress aria-label="Loading driven path" />}
      {track.isError && <Alert severity="error" sx={{ mb: 1 }}>{track.error instanceof Error ? track.error.message : 'The driven path could not be loaded.'}</Alert>}
      {!track.isLoading && !track.isError && track.data?.points.length === 0 && (
        <Alert severity="info" sx={{ mb: 1 }}>No GPS points were recorded for this ride.</Alert>
      )}
      <MapCanvas route={ride.route} track={track.data?.points ?? []} height={height} />
    </>
  )
}
