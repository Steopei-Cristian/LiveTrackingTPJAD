import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import { ConfirmDialog } from '../components/ConfirmDialog'
import type { DriverCreateRequest, DriverResponse, DriverUpdateRequest } from '../contracts/api'
import { DriverFormDialog } from '../features/drivers/DriverFormDialog'
import { DriversTable } from '../features/drivers/DriversTable'
import {
  useCreateDriver,
  useDeleteDriver,
  useDrivers,
  useUpdateDriver,
} from '../features/drivers/driversApi'

type FormState = { open: false } | { open: true; driver: DriverResponse | null }

export function DriversPage() {
  const drivers = useDrivers()
  const createDriver = useCreateDriver()
  const updateDriver = useUpdateDriver()
  const deleteDriver = useDeleteDriver()

  const [form, setForm] = useState<FormState>({ open: false })
  const [toDelete, setToDelete] = useState<DriverResponse | null>(null)

  const editing = form.open ? form.driver : null
  const saveMutation = editing ? updateDriver : createDriver
  const close = () => setForm({ open: false })

  const openForm = (driver: DriverResponse | null) => {
    createDriver.reset()
    updateDriver.reset()
    setForm({ open: true, driver })
  }

  const create = (request: DriverCreateRequest) => createDriver.mutate(request, { onSuccess: close })

  const update = (request: DriverUpdateRequest) => {
    if (editing) updateDriver.mutate({ id: editing.id, ...request }, { onSuccess: close })
  }

  const confirmDelete = () => {
    if (!toDelete) return
    deleteDriver.mutate(toDelete.id, { onSettled: () => setToDelete(null) })
  }

  return (
    <Box sx={{ p: 3 }}>
      <Stack direction="row" sx={{ mb: 2, alignItems: 'center', justifyContent: 'space-between' }}>
        <Typography variant="h5" component="h1">
          Drivers
        </Typography>
        <Button variant="contained" onClick={() => openForm(null)}>
          Add driver
        </Button>
      </Stack>

      {deleteDriver.error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {deleteDriver.error.message}
        </Alert>
      )}

      {drivers.isPending ? (
        <CircularProgress />
      ) : drivers.error ? (
        <Alert severity="error">{drivers.error.message}</Alert>
      ) : (
        <DriversTable drivers={drivers.data} onEdit={openForm} onDelete={setToDelete} />
      )}

      <DriverFormDialog
        open={form.open}
        driver={editing}
        saving={saveMutation.isPending}
        error={saveMutation.error?.message ?? null}
        onCreate={create}
        onUpdate={update}
        onClose={close}
      />

      <ConfirmDialog
        open={toDelete !== null}
        title="Delete driver"
        message={toDelete ? `Delete driver ${toDelete.name}? Their login is removed too.` : ''}
        confirmLabel="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setToDelete(null)}
      />
    </Box>
  )
}
