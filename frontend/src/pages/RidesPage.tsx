import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import ToggleButton from '@mui/material/ToggleButton'
import ToggleButtonGroup from '@mui/material/ToggleButtonGroup'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { ConfirmDialog } from '../components/ConfirmDialog'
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

type Filter = 'ALL' | RideStatus
type FormState = { open: false } | { open: true; ride: RideResponse | null }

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
    <Box sx={{ p: 3 }}>
      <Stack direction="row" sx={{ mb: 2, alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography variant="h5" component="h1">
          Rides
        </Typography>
        <Button variant="contained" onClick={() => openForm(null)}>
          New ride
        </Button>
      </Stack>

      <ToggleButtonGroup
        size="small"
        exclusive
        value={filter}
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
        <CircularProgress />
      ) : rides.error ? (
        <Alert severity="error">{rides.error.message}</Alert>
      ) : (
        <RidesTable
          rides={rides.data}
          vehicles={vehicles.data ?? []}
          drivers={drivers.data ?? []}
          onEdit={openForm}
          onAssign={openAssign}
          onDelete={setToDelete}
          onView={setViewing}
        />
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
    </Box>
  )
}
