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

interface PerTruckSectionProps {
  trucks: StatsResponse['perTruck']
}

/** Rides and km per truck as a table and a bar chart of km per plate. */
export function PerTruckSection({ trucks }: PerTruckSectionProps) {
  return (
    <Card variant="outlined">
      <CardContent>
        <Typography variant="subtitle1" component="h2">
          Trucks
        </Typography>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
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
                  <TableCell colSpan={3}>No completed rides in this period.</TableCell>
                </TableRow>
              ) : (
                trucks.map((truck) => (
                  <TableRow key={truck.vehicleId}>
                    <TableCell>{truck.plate}</TableCell>
                    <TableCell align="right">{truck.rides}</TableCell>
                    <TableCell align="right">{truck.km.toFixed(1)}</TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
          <BarChart
            height={260}
            xAxis={[{ scaleType: 'band', data: trucks.map((truck) => truck.plate) }]}
            series={[{ data: trucks.map((truck) => truck.km), label: 'Km' }]}
            hideLegend
          />
        </Box>
      </CardContent>
    </Card>
  )
}
