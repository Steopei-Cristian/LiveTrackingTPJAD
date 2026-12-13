import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import { ConfirmDialog } from '../components/ConfirmDialog'
import type { VehicleRequest, VehicleResponse } from '../contracts/api'
import { VehicleFormDialog } from '../features/vehicles/VehicleFormDialog'
import { VehiclesTable } from '../features/vehicles/VehiclesTable'
import {
  useCreateVehicle,
  useDeleteVehicle,
  useUpdateVehicle,
  useVehicles,
} from '../features/vehicles/vehiclesApi'

type FormState = { open: false } | { open: true; vehicle: VehicleResponse | null }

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
    <Box sx={{ p: 3 }}>
      <Stack direction="row" sx={{ mb: 2, alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography variant="h5" component="h1">
          Vehicles
        </Typography>
        <Button variant="contained" onClick={() => openForm(null)}>
          Add vehicle
        </Button>
      </Stack>

      {deleteVehicle.error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {deleteVehicle.error.message}
        </Alert>
      )}

      {vehicles.isPending ? (
        <CircularProgress />
      ) : vehicles.error ? (
        <Alert severity="error">{vehicles.error.message}</Alert>
      ) : (
        <VehiclesTable vehicles={vehicles.data} onEdit={openForm} onDelete={setToDelete} />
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
    </Box>
  )
}
