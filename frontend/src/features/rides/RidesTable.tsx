import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import type { DriverResponse, RideResponse, RideStatus, VehicleResponse } from '../../contracts/api'

const STATUS_LABELS: Record<RideStatus, string> = {
  PLANNED: 'Planned',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
}

interface RidesTableProps {
  rides: RideResponse[]
  vehicles: VehicleResponse[]
  drivers: DriverResponse[]
  onEdit: (ride: RideResponse) => void
  onAssign: (ride: RideResponse) => void
  onDelete: (ride: RideResponse) => void
  /** Opens a completed ride's route and driven path. */
  onView: (ride: RideResponse) => void
}

export function RidesTable({ rides, vehicles, drivers, onEdit, onAssign, onDelete, onView }: RidesTableProps) {
  const vehiclePlates = new Map(vehicles.map((v) => [v.id, v.plate]))
  const driverNames = new Map(drivers.map((d) => [d.id, d.name]))

  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Origin</TableCell>
          <TableCell>Destination</TableCell>
          <TableCell>Distance (km)</TableCell>
          <TableCell>Status</TableCell>
          <TableCell>Truck</TableCell>
          <TableCell>Driver</TableCell>
          <TableCell align="right">Actions</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {rides.length === 0 ? (
          <TableRow>
            <TableCell colSpan={7}>No rides yet.</TableCell>
          </TableRow>
        ) : (
          rides.map((ride) => (
            <TableRow
              key={ride.id}
              hover={ride.status === 'COMPLETED'}
              onClick={ride.status === 'COMPLETED' ? () => onView(ride) : undefined}
              sx={ride.status === 'COMPLETED' ? { cursor: 'pointer' } : undefined}
            >
              <TableCell>{ride.origin.label}</TableCell>
              <TableCell>{ride.destination.label}</TableCell>
              <TableCell>{(ride.distanceM / 1000).toFixed(1)}</TableCell>
              <TableCell>{STATUS_LABELS[ride.status]}</TableCell>
              <TableCell>{ride.vehicleId ? (vehiclePlates.get(ride.vehicleId) ?? '—') : '—'}</TableCell>
              <TableCell>{ride.driverId ? (driverNames.get(ride.driverId) ?? '—') : '—'}</TableCell>
              <TableCell align="right">
                {ride.status === 'COMPLETED' && (
                  <Button size="small" onClick={(event) => { event.stopPropagation(); onView(ride) }}>
                    View
                  </Button>
                )}
                {ride.status === 'PLANNED' && (
                  <>
                    <Button size="small" onClick={() => onEdit(ride)}>
                      Edit
                    </Button>
                    <Button size="small" onClick={() => onAssign(ride)}>
                      Assign
                    </Button>
                    <Button size="small" color="error" onClick={() => onDelete(ride)}>
                      Delete
                    </Button>
                  </>
                )}
              </TableCell>
            </TableRow>
          ))
        )}
      </TableBody>
    </Table>
  )
}
