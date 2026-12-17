import Box from '@mui/material/Box'
import { color } from '../theme/tokens'

import type { FleetState } from './fleetState'

const LABELS: Record<FleetState, string> = {
  free: 'Free',
  busy: 'On a ride',
  stale: 'No recent position',
}

/**
 * The legend symbol shared by the map markers, the fleet list and status chips. Shape carries the
 * state as well as colour: a blue ring is free, a filled blue disc with a mint core is on a ride,
 * and a dashed grey ring has no recent position.
 */
export function FleetSymbol({ state, size = 14, title }: { state: FleetState; size?: number; title?: string }) {
  const ring = Math.max(2, Math.round(size / 5))
  const styles =
    state === 'free'
      ? { border: `${ring}px solid ${color.blue}`, backgroundColor: color.paper }
      : state === 'busy'
        ? { background: `radial-gradient(circle, ${color.mint} 0 34%, ${color.blue} 36%)` }
        : { border: `2px dashed ${color.stale}`, backgroundColor: color.paper }
  return (
    <Box
      component="span"
      {...(title === '' ? { 'aria-hidden': true } : { role: 'img', 'aria-label': title ?? LABELS[state] })}
      sx={{ display: 'inline-block', flexShrink: 0, width: size, height: size, borderRadius: '50%', ...styles }}
    />
  )
}
