import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Typography from '@mui/material/Typography'
import { BarChart } from '@mui/x-charts/BarChart'
import { LineChart } from '@mui/x-charts/LineChart'
import type { StatsResponse } from '../../contracts/api'
import { formatDay } from '../../lib/dates'
import { chartColors } from '../../theme/tokens'
import { chartSx } from './chartStyle'

// Props of StatsCharts.
interface StatsChartsProps {
  /** One entry per day of the period, with completed rides and km. */
  perDay: StatsResponse['perDay']
}

/**
 * Completed rides per day as bars and km per day as a line. A chart with no data shows an
 * "empty period" overlay.
 *
 * @param props the component props, `perDay`: daily totals from the statistics response.
 * @returns the two chart cards.
 */
export function StatsCharts({ perDay }: StatsChartsProps) {
  const days = perDay.map((day) => formatDay(day.date))
  // With an all-zero period the axes would collapse to a single 0.00… tick; keep a readable 0–1 range.
  const noRides = perDay.every((day) => day.completedRides === 0)
  const noKm = perDay.every((day) => day.km === 0)
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
      <Card sx={{ position: 'relative' }}>
        <CardContent>
          <Typography variant="subtitle1" component="h2">
            Completed rides per day
          </Typography>
          {noRides && <EmptyChart />}
          <BarChart
            height={260}
            xAxis={[{ scaleType: 'band', data: days, categoryGapRatio: 0.45 }]}
            yAxis={[{ min: 0, max: noRides ? 1 : undefined, tickMinStep: 1 }]}
            series={[{ data: perDay.map((day) => day.completedRides), label: 'Rides', color: chartColors[0] }]}
            borderRadius={6}
            grid={{ horizontal: true }}
            hideLegend
            sx={chartSx}
          />
        </CardContent>
      </Card>
      <Card sx={{ position: 'relative' }}>
        <CardContent>
          <Typography variant="subtitle1" component="h2">
            Kilometres per day
          </Typography>
          {noKm && <EmptyChart />}
          <LineChart
            height={260}
            xAxis={[{ scaleType: 'point', data: days }]}
            yAxis={[{ min: 0, max: noKm ? 1 : undefined, tickMinStep: 1 }]}
            series={[{ data: perDay.map((day) => day.km), label: 'Km', showMark: perDay.length <= 31, area: true, curve: 'linear', color: chartColors[1] }]}
            grid={{ horizontal: true }}
            hideLegend
            sx={{ ...chartSx, '& .MuiLineChart-area': { fillOpacity: 0.12 } }}
          />
        </CardContent>
      </Card>
    </Box>
  )
}

// Said over the flat axes, so an empty period reads as "nothing yet" rather than a broken chart.
function EmptyChart() {
  return (
    <Box
      sx={{
        position: 'absolute',
        left: '50%',
        top: '50%',
        transform: 'translate(-50%, -50%)',
        px: 2,
        py: 1,
        borderRadius: '12px',
        bgcolor: 'background.paper',
        border: 1,
        borderColor: 'divider',
        textAlign: 'center',
        zIndex: 1,
        pointerEvents: 'none',
      }}
    >
      <Typography variant="body2" sx={{ fontWeight: 600 }}>No completed rides in this period</Typography>
      <Typography variant="caption" component="p">Pick a longer period or another driver.</Typography>
    </Box>
  )
}
