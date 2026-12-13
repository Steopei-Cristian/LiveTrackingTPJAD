import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import type { DriverResponse } from '../../contracts/api'

interface DriversTableProps {
  drivers: DriverResponse[]
  onEdit: (driver: DriverResponse) => void
  onDelete: (driver: DriverResponse) => void
}

export function DriversTable({ drivers, onEdit, onDelete }: DriversTableProps) {
  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Name</TableCell>
          <TableCell>Phone</TableCell>
          <TableCell>Licence</TableCell>
          <TableCell>Status</TableCell>
          <TableCell align="right">Actions</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {drivers.length === 0 ? (
          <TableRow>
            <TableCell colSpan={5}>No drivers yet.</TableCell>
          </TableRow>
        ) : (
          drivers.map((driver) => (
            <TableRow key={driver.id}>
              <TableCell>{driver.name}</TableCell>
              <TableCell>{driver.phone}</TableCell>
              <TableCell>{driver.licenceNo}</TableCell>
              <TableCell>{driver.free ? 'Free' : 'On a ride'}</TableCell>
              <TableCell align="right">
                <Button size="small" onClick={() => onEdit(driver)}>
                  Edit
                </Button>
                <Button size="small" color="error" onClick={() => onDelete(driver)}>
                  Delete
                </Button>
              </TableCell>
            </TableRow>
          ))
        )}
      </TableBody>
    </Table>
  )
}
