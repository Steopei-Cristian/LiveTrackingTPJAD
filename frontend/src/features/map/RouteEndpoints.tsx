import SportsScoreIcon from '@mui/icons-material/SportsScore'
import TripOriginIcon from '@mui/icons-material/TripOrigin'
import { Marker } from 'react-map-gl/mapbox'
import type { LatLon } from '../../contracts/api'
import { color, shadow } from '../../theme/tokens'

// Circular badge style shared by the start and end markers.
const badge = (background: string, foreground: string, ring: string) => ({
  display: 'flex',
  padding: 4,
  borderRadius: 999,
  border: `2px solid ${ring}`,
  background,
  color: foreground,
  boxShadow: shadow.raised,
})

/**
 * Start and end markers, so a route line reads in one direction: a blue ring for the start and a dark
 * chequered-flag badge for the end. Render inside a react-map-gl `Map`.
 *
 * @param props the component props, `start`: where the route begins; `end`: where the route ends.
 * @returns the two markers.
 */
export function RouteEndpoints({ start, end }: {
  /** Where the route begins. */
  start: LatLon
  /** Where the route ends. */
  end: LatLon
}) {
  return (
    <>
      <Marker longitude={start.lon} latitude={start.lat} anchor="center">
        <span role="img" aria-label="Start" title="Start" style={badge(color.paper, color.blue, color.blue)}>
          <TripOriginIcon sx={{ fontSize: 14 }} />
        </span>
      </Marker>
      <Marker longitude={end.lon} latitude={end.lat} anchor="center">
        <span role="img" aria-label="End" title="End" style={badge(color.ink, color.paper, color.paper)}>
          <SportsScoreIcon sx={{ fontSize: 16 }} />
        </span>
      </Marker>
    </>
  )
}
