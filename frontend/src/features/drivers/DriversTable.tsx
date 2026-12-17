import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import { AvailabilityCell, EmptyRow } from '../../components/TableSheet'
import type { DriverResponse } from '../../contracts/api'

/** Props of {@link DriversTable}. */
interface DriversTableProps {
  /** Drivers to list, one row each. */
  drivers: DriverResponse[]
  /** Called with the driver whose Edit button was pressed. */
  onEdit: (driver: DriverResponse) => void
  /** Called with the driver whose Delete button was pressed. */
  onDelete: (driver: DriverResponse) => void
}

/**
 * Table of drivers with their phone, licence, availability and Edit/Delete actions; shows a hint
 * row when the list is empty.
 *
 * @param props - See `DriversTableProps`.
 * @returns The table element.
 */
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
          <EmptyRow colSpan={5} title="No drivers yet." hint="Add a driver to give them a login." />
        ) : (
          drivers.map((driver) => (
            <TableRow key={driver.id}>
              <TableCell sx={{ fontWeight: 600 }}>{driver.name}</TableCell>
              <TableCell>{driver.phone}</TableCell>
              <TableCell>{driver.licenceNo}</TableCell>
              <TableCell><AvailabilityCell free={driver.free}>{driver.free ? 'Free' : 'On a ride'}</AvailabilityCell></TableCell>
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
