import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Typography from '@mui/material/Typography'
import { BarChart } from '@mui/x-charts/BarChart'
import { LineChart } from '@mui/x-charts/LineChart'
import dayjs from 'dayjs'
import type { StatsResponse } from '../../contracts/api'

interface StatsChartsProps {
  perDay: StatsResponse['perDay']
}

/** Completed rides per day as bars and km per day as a line. */
export function StatsCharts({ perDay }: StatsChartsProps) {
  const days = perDay.map((day) => dayjs(day.date).format('D MMM'))
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
      <Card variant="outlined">
        <CardContent>
          <Typography variant="subtitle1" component="h2">
            Completed rides per day
          </Typography>
          <BarChart
            height={280}
            xAxis={[{ scaleType: 'band', data: days }]}
            series={[{ data: perDay.map((day) => day.completedRides), label: 'Rides' }]}
            hideLegend
          />
        </CardContent>
      </Card>
      <Card variant="outlined">
        <CardContent>
          <Typography variant="subtitle1" component="h2">
            Kilometres per day
          </Typography>
          <LineChart
            height={280}
            xAxis={[{ scaleType: 'point', data: days }]}
            series={[{ data: perDay.map((day) => day.km), label: 'Km', showMark: perDay.length <= 31 }]}
            hideLegend
          />
        </CardContent>
      </Card>
    </Box>
  )
}
