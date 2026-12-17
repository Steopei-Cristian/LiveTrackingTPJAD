import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Typography from '@mui/material/Typography'
import { BarChart } from '@mui/x-charts/BarChart'
import type { StatsResponse } from '../../contracts/api'
import { chartColors } from '../../theme/tokens'
import { chartSx } from './chartStyle'

// Props of PerTruckSection.
interface PerTruckSectionProps {
  /** Per-truck totals (rides and km) for the selected period. */
  trucks: StatsResponse['perTruck']
}

/**
 * Rides and km per truck as a table and a bar chart of km per plate.
 *
 * @param props the component props, `trucks`: per-truck totals from the statistics response.
 * @returns the card; an empty list shows a "No completed rides" row.
 */
export function PerTruckSection({ trucks }: PerTruckSectionProps) {
  return (
    <Card>
      <CardContent>
        <Typography variant="subtitle1" component="h2" sx={{ mb: 1 }}>
          Trucks
        </Typography>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2, alignItems: 'start' }}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Plate</TableCell>
                <TableCell align="right">Rides</TableCell>
                <TableCell align="right">Km</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {trucks.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={3} sx={{ color: 'text.secondary' }}>No completed rides in this period.</TableCell>
                </TableRow>
              ) : (
                trucks.map((truck) => (
                  <TableRow key={truck.vehicleId}>
                    <TableCell sx={{ fontWeight: 600 }}>{truck.plate}</TableCell>
                    <TableCell align="right">{truck.rides}</TableCell>
                    <TableCell align="right">{truck.km.toFixed(1)}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          <BarChart
            height={260}
            xAxis={[{ scaleType: 'band', data: trucks.map((truck) => truck.plate), categoryGapRatio: 0.45 }]}
            series={[{ data: trucks.map((truck) => truck.km), label: 'Km', color: chartColors[1] }]}
            yAxis={[{ min: 0 }]}
            borderRadius={6}
            grid={{ horizontal: true }}
            hideLegend
            sx={chartSx}
          />
        </Box>
      </CardContent>
    </Card>
  )
}
