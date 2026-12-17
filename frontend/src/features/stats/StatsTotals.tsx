import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import type { StatsResponse } from '../../contracts/api'
import { color, radius } from '../../theme/tokens'

// Props of StatsTotals.
interface StatsTotalsProps {
  /** The statistics response to summarise. */
  stats: StatsResponse
}

/**
 * The period's totals as one ruled strip, like the summary row of an atlas legend: completed rides,
 * total km, average km per ride, and the current in-progress and planned counts (these two are "now",
 * independent of the period).
 *
 * @param props the component props, `stats`: the statistics response.
 * @returns the strip of five cells.
 */
export function StatsTotals({ stats }: StatsTotalsProps) {
  const cells = [
    { label: 'Completed rides', value: String(stats.rides.completed) },
    { label: 'Total km', value: stats.distance.totalKm.toFixed(1) },
    { label: 'Average km per ride', value: stats.distance.averageKmPerRide.toFixed(1) },
    { label: 'In progress (now)', value: String(stats.rides.inProgress), live: true },
    { label: 'Planned (now)', value: String(stats.rides.planned) },
  ]
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(3, 1fr)', md: 'repeat(5, 1fr)' },
        bgcolor: color.paper,
        border: `1px solid ${color.hairline}`,
        borderRadius: `${radius.lg}px`,
        overflow: 'hidden',
      }}
    >
      {cells.map((cell) => (
        <Box
          key={cell.label}
          sx={{ px: 2.5, py: 2, borderRight: `1px solid ${color.hairline}`, borderBottom: { xs: `1px solid ${color.hairline}`, md: 0 }, mr: '-1px' }}
        >
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
            {cell.live && (
              <Box component="span" aria-hidden sx={{ width: 8, height: 8, borderRadius: '50%', background: `radial-gradient(circle, ${color.mint} 0 34%, ${color.blue} 36%)` }} />
            )}
            <Typography variant="body2" color="text.secondary">
              {cell.label}
            </Typography>
          </Box>
          <Typography component="p" sx={{ fontSize: '1.75rem', fontWeight: 700, lineHeight: 1.2, mt: 0.5, letterSpacing: '-0.01em' }}>
            {cell.value}
          </Typography>
        </Box>
      ))}
    </Box>
  )
}
