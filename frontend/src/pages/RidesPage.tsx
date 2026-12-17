import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { Page, PageHeader } from '../components/PageHeader'
import { TableSheet } from '../components/TableSheet'
import type { AssignmentRequest, RideRequest, RideResponse, RideStatus } from '../contracts/api'
import { useDrivers } from '../features/drivers/driversApi'
import { AssignDialog } from '../features/rides/AssignDialog'
import { RideFormDialog } from '../features/rides/RideFormDialog'
import { RideViewDialog } from '../features/rides/RideViewDialog'
import { RidesTable } from '../features/rides/RidesTable'
import {
  useAssignRide,
  useCreateRide,
  useDeleteRide,
  useRides,
  useUpdateRide,
} from '../features/rides/ridesApi'
import { useVehicles } from '../features/vehicles/vehiclesApi'

/** Status filter of the list: every ride, or one status. */
type Filter = 'ALL' | RideStatus
/** State of the create/edit dialog: closed, or open for a new ride (`null`) or for editing one. */
type FormState = { open: false } | { open: true; ride: RideResponse | null }

/**
 * Dispatcher page for rides: a status filter, the rides table, and dialogs to create, edit,
 * assign, view and delete a ride. A notification can deep-link here with `?view=<rideId>` to open
 * that ride's detail dialog. API errors are shown inline.
 *
 * @returns The page element.
 */
export function RidesPage() {
  const [filter, setFilter] = useState<Filter>('ALL')
  const rides = useRides(filter === 'ALL' ? undefined : filter)
  const allRides = useRides()
  const vehicles = useVehicles()
  const drivers = useDrivers()
  const createRide = useCreateRide()
  const updateRide = useUpdateRide()
  const deleteRide = useDeleteRide()
  const assignRide = useAssignRide()

  const [form, setForm] = useState<FormState>({ open: false })
  const [assigning, setAssigning] = useState<RideResponse | null>(null)
  const [toDelete, setToDelete] = useState<RideResponse | null>(null)
  const [viewing, setViewing] = useState<RideResponse | null>(null)
  const [searchParams, setSearchParams] = useSearchParams()
  // A notification links here with ?view=<rideId>. An id that is not in the list is ignored.
  const viewId = searchParams.get('view')
  const shownRide = viewing ?? (viewId ? allRides.data?.find((ride) => ride.id === viewId) ?? null : null)

  const closeView = () => {
    setViewing(null)
    if (viewId) {
      setSearchParams(
        (current) => {
          const next = new URLSearchParams(current)
          next.delete('view')
          return next
        },
        { replace: true },
      )
    }
  }

  const editing = form.open ? form.ride : null
  const saveMutation = editing ? updateRide : createRide

  const openForm = (ride: RideResponse | null) => {
    createRide.reset()
    updateRide.reset()
    setForm({ open: true, ride })
  }

  const openAssign = (ride: RideResponse) => {
    assignRide.reset()
    setAssigning(ride)
  }

  const save = (request: RideRequest) => {
    const done = { onSuccess: () => setForm({ open: false }) }
    if (editing) updateRide.mutate({ id: editing.id, ...request }, done)
    else createRide.mutate(request, done)
  }

  const assign = (request: AssignmentRequest) => {
    if (!assigning) return
    assignRide.mutate({ id: assigning.id, ...request }, { onSuccess: () => setAssigning(null) })
  }

  const confirmDelete = () => {
    if (!toDelete) return
    deleteRide.mutate(toDelete.id, { onSettled: () => setToDelete(null) })
  }

  return (
    <Page>
      <PageHeader
        title="Rides"
        subtitle={allRides.data ? rideSummary(allRides.data) : 'Plan, assign and follow rides'}
        actions={
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => openForm(null)}>
            New ride
          </Button>
        }
      />

      <ToggleButtonGroup
        size="small"
        exclusive
        value={filter}
        aria-label="Ride status"
        onChange={(_e, next: Filter | null) => {
          if (next) setFilter(next)
        }}
        sx={{ mb: 2 }}
      >
        <ToggleButton value="ALL">All</ToggleButton>
        <ToggleButton value="PLANNED">Planned</ToggleButton>
        <ToggleButton value="IN_PROGRESS">In progress</ToggleButton>
        <ToggleButton value="COMPLETED">Completed</ToggleButton>
      </ToggleButtonGroup>

      {deleteRide.error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {deleteRide.error.message}
        </Alert>
      )}

      {rides.isPending ? (
        <CircularProgress aria-label="Loading rides" />
      ) : rides.error ? (
        <Alert severity="error">{rides.error.message}</Alert>
      ) : (
        <TableSheet>
        <RidesTable
          rides={rides.data}
          vehicles={vehicles.data ?? []}
          drivers={drivers.data ?? []}
          onEdit={openForm}
          onAssign={openAssign}
          onDelete={setToDelete}
          onView={setViewing}
        />
        </TableSheet>
      )}

      <RideFormDialog
        open={form.open}
        ride={editing}
        saving={saveMutation.isPending}
        error={saveMutation.error?.message ?? null}
        onSave={save}
        onClose={() => setForm({ open: false })}
      />

      <AssignDialog
        open={assigning !== null}
        ride={assigning}
        vehicles={vehicles.data ?? []}
        drivers={drivers.data ?? []}
        saving={assignRide.isPending}
        error={assignRide.error?.message ?? null}
        onAssign={assign}
        onClose={() => setAssigning(null)}
      />

      <RideViewDialog
        ride={shownRide}
        details={shownRide ? [
          vehicles.data?.find((v) => v.id === shownRide.vehicleId)?.plate,
          drivers.data?.find((d) => d.id === shownRide.driverId)?.name,
        ].filter(Boolean).join(' · ') : undefined}
        onClose={closeView}
      />

      <ConfirmDialog
        open={toDelete !== null}
        title="Delete ride"
        message={toDelete ? `Delete ride from ${toDelete.origin.label} to ${toDelete.destination.label}?` : ''}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setToDelete(null)}
      />
    </Page>
  )
}

/** One-line count of rides per status for the page subtitle. */
function rideSummary(rides: RideResponse[]): string {
  const count = (status: RideStatus) => rides.filter((ride) => ride.status === status).length
  return `${count('PLANNED')} planned · ${count('IN_PROGRESS')} in progress · ${count('COMPLETED')} completed`
}
