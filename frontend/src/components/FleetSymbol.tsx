import Box from '@mui/material/Box'
import { color } from '../theme/tokens'

import type { FleetState } from './fleetState'

/** Default accessible names per state. */
const LABELS: Record<FleetState, string> = {
  free: 'Free',
  busy: 'On a ride',
  stale: 'No signal',
}

/**
 * The legend symbol shared by the map markers, the fleet list and status chips. Shape carries the
 * state as well as colour: a blue ring is free, a filled blue disc with a mint core is on a ride,
 * and a dashed grey ring has no recent position.
 *
 * @param props - Component props.
 * @param props.state - Which legend state to draw.
 * @param props.size - Diameter in pixels; defaults to 14.
 * @param props.title - Accessible name; defaults to the state's label. Pass an empty string when a
 *   visible label sits next to the symbol, which hides it from assistive technology.
 * @returns The symbol element.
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
