import AddRoundedIcon from '@mui/icons-material/AddRounded'
import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import { useState } from 'react'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { Page, PageHeader } from '../components/PageHeader'
import { TableSheet } from '../components/TableSheet'
import { plural } from '../lib/plural'
import type { DriverCreateRequest, DriverResponse, DriverUpdateRequest } from '../contracts/api'
import { DriverFormDialog } from '../features/drivers/DriverFormDialog'
import { DriversTable } from '../features/drivers/DriversTable'
import {
  useCreateDriver,
  useDeleteDriver,
  useDrivers,
  useUpdateDriver,
} from '../features/drivers/driversApi'

/** State of the add/edit dialog: closed, or open for a new driver (`null`) or for editing one. */
type FormState = { open: false } | { open: true; driver: DriverResponse | null }

/**
 * Dispatcher page that lists drivers and lets the dispatcher add, edit and delete them. Mutations
 * refresh the list through the invalidating hooks in `driversApi`; deleting asks for confirmation
 * and removes the driver's login as well. Errors from the API are shown inline.
 *
 * @returns The page element.
 */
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
    <Page>
      <PageHeader
        title="Drivers"
        subtitle={drivers.data ? `${plural(drivers.data.length, 'driver')} · ${drivers.data.filter((d) => d.free).length} free` : 'Drivers and their logins'}
        actions={
          <Button variant="contained" startIcon={<AddRoundedIcon />} onClick={() => openForm(null)}>
            Add driver
          </Button>
        }
      />

      {deleteDriver.error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {deleteDriver.error.message}
        </Alert>
      )}

      {drivers.isPending ? (
        <CircularProgress aria-label="Loading" />
      ) : drivers.error ? (
        <Alert severity="error">{drivers.error.message}</Alert>
      ) : (
        <TableSheet>
          <DriversTable drivers={drivers.data} onEdit={openForm} onDelete={setToDelete} />
        </TableSheet>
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
    </Page>
  )
}
