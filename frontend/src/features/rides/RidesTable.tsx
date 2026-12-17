import Button from '@mui/material/Button'
import Table from '@mui/material/Table'
import TableBody from '@mui/material/TableBody'
import TableCell from '@mui/material/TableCell'
import TableHead from '@mui/material/TableHead'
import TableRow from '@mui/material/TableRow'
import { EmptyRow } from '../../components/TableSheet'
import { RideStatusChip } from '../../components/RideStatusChip'
import type { DriverResponse, RideResponse, VehicleResponse } from '../../contracts/api'

// Props of RidesTable.
interface RidesTableProps {
  /** Rides to list, one row each. */
  rides: RideResponse[]
  /** Trucks, used to turn a ride's `vehicleId` into a plate. */
  vehicles: VehicleResponse[]
  /** Drivers, used to turn a ride's `driverId` into a name. */
  drivers: DriverResponse[]
  /** Called when Edit is clicked (planned rides only). */
  onEdit: (ride: RideResponse) => void
  /** Called when Assign is clicked (planned rides only). */
  onAssign: (ride: RideResponse) => void
  /** Called when Delete is clicked (planned rides only). */
  onDelete: (ride: RideResponse) => void
  /** Opens a completed ride's route and driven path. */
  onView: (ride: RideResponse) => void
}

/**
 * Table of rides for the dispatcher. Planned rides offer Edit, Assign and Delete; completed rides are
 * clickable and offer View; in-progress rides have no actions. An empty list shows a hint row.
 *
 * @param props see the props type above: `rides`, `vehicles`, `drivers`, `onEdit`, `onAssign`, `onDelete`, `onView`.
 * @returns the table.
 */
export function RidesTable({ rides, vehicles, drivers, onEdit, onAssign, onDelete, onView }: RidesTableProps) {
  const vehiclePlates = new Map(vehicles.map((v) => [v.id, v.plate]))
  const driverNames = new Map(drivers.map((d) => [d.id, d.name]))

  return (
    <Table size="small">
      <TableHead>
        <TableRow>
          <TableCell>Origin</TableCell>
          <TableCell>Destination</TableCell>
          <TableCell align="right">Distance (km)</TableCell>
          <TableCell>Status</TableCell>
          <TableCell>Truck</TableCell>
          <TableCell>Driver</TableCell>
          <TableCell align="right">Actions</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {rides.length === 0 ? (
          <EmptyRow colSpan={7} title="No rides yet." hint="Create one with New ride, then assign a truck and a driver." />
        ) : (
          rides.map((ride) => (
            <TableRow
              key={ride.id}
              hover={ride.status === 'COMPLETED'}
              onClick={ride.status === 'COMPLETED' ? () => onView(ride) : undefined}
              sx={ride.status === 'COMPLETED' ? { cursor: 'pointer' } : undefined}
            >
              <TableCell sx={{ fontWeight: 600 }}>{ride.origin.label}</TableCell>
              <TableCell>{ride.destination.label}</TableCell>
              <TableCell align="right">{(ride.distanceM / 1000).toFixed(1)}</TableCell>
              <TableCell><RideStatusChip status={ride.status} /></TableCell>
              <TableCell>{ride.vehicleId ? (vehiclePlates.get(ride.vehicleId) ?? '—') : '—'}</TableCell>
              <TableCell>{ride.driverId ? (driverNames.get(ride.driverId) ?? '—') : '—'}</TableCell>
              <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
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
