import SportsScoreIcon from '@mui/icons-material/SportsScore'
import TripOriginIcon from '@mui/icons-material/TripOrigin'
import { Marker } from 'react-map-gl/mapbox'
import type { LatLon } from '../../contracts/api'

const badge = (background: string) => ({
  display: 'flex',
  padding: 3,
  borderRadius: 14,
  border: '2px solid white',
  background,
  color: 'white',
  boxShadow: '0 1px 3px rgba(0,0,0,0.4)',
})

/** Start and end markers, so a route line reads in one direction. Render inside a react-map-gl Map. */
export function RouteEndpoints({ start, end }: { start: LatLon; end: LatLon }) {
  return (
    <>
      <Marker longitude={start.lon} latitude={start.lat} anchor="center">
        <span role="img" aria-label="Start" title="Start" style={badge('#2e7d32')}>
          <TripOriginIcon sx={{ fontSize: 18 }} />
        </span>
      </Marker>
      <Marker longitude={end.lon} latitude={end.lat} anchor="center">
        <span role="img" aria-label="End" title="End" style={badge('#c62828')}>
          <SportsScoreIcon sx={{ fontSize: 18 }} />
        </span>
      </Marker>
    </>
  )
}
