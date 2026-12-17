import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import { useState } from 'react'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { Page, PageHeader } from '../components/PageHeader'
import { TableSheet } from '../components/TableSheet'
import { plural } from '../lib/plural'
import type { VehicleRequest, VehicleResponse } from '../contracts/api'
import { VehicleFormDialog } from '../features/vehicles/VehicleFormDialog'
import { VehiclesTable } from '../features/vehicles/VehiclesTable'
import {
  useCreateVehicle,
  useDeleteVehicle,
  useUpdateVehicle,
  useVehicles,
} from '../features/vehicles/vehiclesApi'

/** State of the add/edit dialog: closed, or open for a new vehicle (`null`) or for editing one. */
type FormState = { open: false } | { open: true; vehicle: VehicleResponse | null }

/**
 * Dispatcher page that lists the fleet's vehicles and lets the dispatcher add, edit and delete
 * them. Mutations refresh the list through the invalidating hooks in `vehiclesApi`; deleting asks
 * for confirmation. Errors from the API are shown inline.
 *
 * @returns The page element.
 */
export function VehiclesPage() {
  const vehicles = useVehicles()
  const createVehicle = useCreateVehicle()
  const updateVehicle = useUpdateVehicle()
  const deleteVehicle = useDeleteVehicle()

  const [form, setForm] = useState<FormState>({ open: false })
  const [toDelete, setToDelete] = useState<VehicleResponse | null>(null)

  const editing = form.open ? form.vehicle : null
  const saveMutation = editing ? updateVehicle : createVehicle

  const openForm = (vehicle: VehicleResponse | null) => {
    createVehicle.reset()
    updateVehicle.reset()
    setForm({ open: true, vehicle })
  }

  const save = (request: VehicleRequest) => {
    const done = { onSuccess: () => setForm({ open: false }) }
    if (editing) updateVehicle.mutate({ id: editing.id, ...request }, done)
    else createVehicle.mutate(request, done)
  }

  const confirmDelete = () => {
    if (!toDelete) return
    deleteVehicle.mutate(toDelete.id, { onSettled: () => setToDelete(null) })
  }

  return (
    <Page>
      <PageHeader
        title="Vehicles"
        subtitle={vehicles.data ? `${plural(vehicles.data.length, 'truck')} · ${vehicles.data.filter((v) => v.free).length} free` : 'Trucks in the fleet'}
        actions={
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => openForm(null)}>
            Add vehicle
          </Button>
        }
      />

      {deleteVehicle.error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {deleteVehicle.error.message}
        </Alert>
      )}

      {vehicles.isPending ? (
        <CircularProgress aria-label="Loading" />
      ) : vehicles.error ? (
        <Alert severity="error">{vehicles.error.message}</Alert>
      ) : (
        <TableSheet>
          <VehiclesTable vehicles={vehicles.data} onEdit={openForm} onDelete={setToDelete} />
        </TableSheet>
      )}

      <VehicleFormDialog
        open={form.open}
        vehicle={editing}
        saving={saveMutation.isPending}
        error={saveMutation.error?.message ?? null}
        onSave={save}
        onClose={() => setForm({ open: false })}
      />

      <ConfirmDialog
        open={toDelete !== null}
        title="Delete vehicle"
        message={toDelete ? `Delete vehicle ${toDelete.plate}?` : ''}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setToDelete(null)}
      />
    </Page>
  )
}
