import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Typography from '@mui/material/Typography'
import type { StatsResponse } from '../../contracts/api'

interface StatsTotalsProps {
  stats: StatsResponse
}

export function StatsTotals({ stats }: StatsTotalsProps) {
  const cards = [
    { label: 'Completed rides', value: String(stats.rides.completed) },
    { label: 'Total km', value: stats.distance.totalKm.toFixed(1) },
    { label: 'Average km per ride', value: stats.distance.averageKmPerRide.toFixed(1) },
    { label: 'In progress (now)', value: String(stats.rides.inProgress) },
    { label: 'Planned (now)', value: String(stats.rides.planned) },
  ]
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 2 }}>
      {cards.map((card) => (
        <Card key={card.label} variant="outlined">
          <CardContent>
            <Typography variant="body2" color="text.secondary">
              {card.label}
            </Typography>
            <Typography variant="h4" component="p">
              {card.value}
            </Typography>
          </CardContent>
        </Card>
      ))}
    </Box>
  )
}
