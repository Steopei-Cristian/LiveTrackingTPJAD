import Box from '@mui/material/Box'
import type { RideStatus } from '../contracts/api'
import { color, radius } from '../theme/tokens'

/** Display text per status. */
const RIDE_STATUS_LABELS: Record<RideStatus, string> = {
  PLANNED: 'Planned',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
}

/** Chip colours and the status dot style per status. */
const LOOK: Record<RideStatus, { bg: string; fg: string; dot: object }> = {
  PLANNED: { bg: color.sunken, fg: color.inkSecondary, dot: { border: `2px solid ${color.inkMuted}` } },
  IN_PROGRESS: {
    bg: color.blue50,
    fg: color.blue700,
    dot: { background: `radial-gradient(circle, ${color.mint} 0 34%, ${color.blue} 36%)`, animation: 'lt-pulse 2s infinite' },
  },
  COMPLETED: { bg: color.successSoft, fg: color.success, dot: { backgroundColor: color.success } },
}

/**
 * Ride status as a legend chip: a symbol plus the label, so it never relies on colour alone.
 *
 * @param props - Component props.
 * @param props.status - The ride's status.
 * @returns The chip element.
 */
export function RideStatusChip({ status }: { status: RideStatus }) {
  const look = LOOK[status]
  return (
    <Box
      component="span"
      sx={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: 0.75,
        height: 24,
        px: 1.25,
        borderRadius: `${radius.pill}px`,
        bgcolor: look.bg,
        color: look.fg,
        fontSize: '0.75rem',
        fontWeight: 600,
        whiteSpace: 'nowrap',
      }}
    >
      <Box component="span" aria-hidden sx={{ width: 10, height: 10, borderRadius: '50%', flexShrink: 0, ...look.dot }} />
      {RIDE_STATUS_LABELS[status]}
    </Box>
  )
}
