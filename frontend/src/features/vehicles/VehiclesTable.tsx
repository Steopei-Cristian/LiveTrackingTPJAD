import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import type { VehicleResponse } from '../../contracts/api'

interface VehiclesTableProps {
  vehicles: VehicleResponse[]
  onEdit: (vehicle: VehicleResponse) => void
  onDelete: (vehicle: VehicleResponse) => void
}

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
          <TableRow>
            <TableCell colSpan={5}>No vehicles yet.</TableCell>
          </TableRow>
        ) : (
          vehicles.map((vehicle) => (
            <TableRow key={vehicle.id}>
              <TableCell>{vehicle.plate}</TableCell>
              <TableCell>{vehicle.model}</TableCell>
              <TableCell>
                {vehicle.depotLat.toFixed(4)}, {vehicle.depotLon.toFixed(4)}
              </TableCell>
              <TableCell>{vehicle.free ? 'Free' : 'On a ride'}</TableCell>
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
