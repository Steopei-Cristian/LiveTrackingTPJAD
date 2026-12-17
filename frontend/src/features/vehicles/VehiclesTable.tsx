import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import { AvailabilityCell, EmptyRow } from '../../components/TableSheet'
import type { VehicleResponse } from '../../contracts/api'

/** Props of {@link VehiclesTable}. */
interface VehiclesTableProps {
  /** Vehicles to list, one row each. */
  vehicles: VehicleResponse[]
  /** Called with the vehicle whose Edit button was pressed. */
  onEdit: (vehicle: VehicleResponse) => void
  /** Called with the vehicle whose Delete button was pressed. */
  onDelete: (vehicle: VehicleResponse) => void
}

/**
 * Table of vehicles with their model, depot, availability and Edit/Delete actions; shows a hint
 * row when the list is empty.
 *
 * @param props - See `VehiclesTableProps`.
 * @returns The table element.
 */
export function VehiclesTable({ vehicles, onEdit, onDelete }: VehiclesTableProps) {
  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Plate</TableCell>
          <TableCell>Model</TableCell>
          <TableCell>Depot</TableCell>
          <TableCell>Status</TableCell>
          <TableCell align="right">Actions</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {vehicles.length === 0 ? (
          <EmptyRow colSpan={5} title="No vehicles yet." hint="Add the first truck to see it on the map." />
        ) : (
          vehicles.map((vehicle) => (
            <TableRow key={vehicle.id}>
              <TableCell sx={{ fontWeight: 600 }}>{vehicle.plate}</TableCell>
              <TableCell>{vehicle.model}</TableCell>
              <TableCell sx={{ color: 'text.secondary' }}>
                {vehicle.depotLat.toFixed(4)}, {vehicle.depotLon.toFixed(4)}
              </TableCell>
              <TableCell><AvailabilityCell free={vehicle.free}>{vehicle.free ? 'Free' : 'On a ride'}</AvailabilityCell></TableCell>
              <TableCell align="right">
                <Button size="small" onClick={() => onEdit(vehicle)}>
                  Edit
                </Button>
                <Button size="small" color="error" onClick={() => onDelete(vehicle)}>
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
