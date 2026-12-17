import Card from '@mui/material/Card'
import CardContent from '@mui/material/CardContent'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import Typography from '@mui/material/Typography'
import type { StatsResponse } from '../../contracts/api'

type DriverRow = StatsResponse['perDriver'][number]

interface PerDriverTableProps {
  drivers: DriverRow[]
  /** Filters the whole dashboard to this driver. */
  onSelect: (driver: DriverRow) => void
}

export function PerDriverTable({ drivers, onSelect }: PerDriverTableProps) {
  return (
    <Card>
      <CardContent sx={{ pb: 1 }}>
        <Typography variant="subtitle1" component="h2">
          Drivers
        </Typography>
        <Typography variant="caption" component="p" sx={{ mb: 1 }}>
          Select a driver to see only their rides.
        </Typography>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Driver</TableCell>
              <TableCell align="right">Rides</TableCell>
              <TableCell align="right">Km</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {drivers.length === 0 ? (
              <TableRow>
                <TableCell colSpan={3} sx={{ color: 'text.secondary' }}>No completed rides in this period.</TableCell>
              </TableRow>
            ) : (
              drivers.map((driver) => (
                <TableRow
                  key={driver.driverId}
                  hover
                  tabIndex={0}
                  onClick={() => onSelect(driver)}
                  onKeyDown={(event) => {
                    if (event.key === 'Enter') onSelect(driver)
                  }}
                  sx={{ cursor: 'pointer' }}
                >
                  <TableCell sx={{ fontWeight: 600, color: 'primary.dark' }}>{driver.name}</TableCell>
                  <TableCell align="right">{driver.rides}</TableCell>
                  <TableCell align="right">{driver.km.toFixed(1)}</TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  )
}
