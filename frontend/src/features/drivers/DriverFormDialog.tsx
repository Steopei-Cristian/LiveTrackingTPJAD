import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { useState } from 'react'
import type { DriverCreateRequest, DriverResponse, DriverUpdateRequest } from '../../contracts/api'

/** Loose email shape check; the backend validates for real. */
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
/** Minimum length of a new driver's password, the same limit the backend enforces. */
const MIN_PASSWORD = 8

/** Props of {@link DriverFormDialog}. */
interface DriverFormDialogProps {
  /** Whether the dialog is shown. */
  open: boolean
  /** null to add a driver (with a login), a driver to edit its details only. */
  driver: DriverResponse | null
  /** True while the save request runs; disables the Save button. */
  saving: boolean
  /** Message of a failed save, shown above the fields; null for none. */
  error: string | null
  /** Called with the trimmed form values when a new driver is saved. */
  onCreate: (request: DriverCreateRequest) => void
  /** Called with the trimmed details when an existing driver is saved. */
  onUpdate: (request: DriverUpdateRequest) => void
  /** Called on Cancel, Escape or a click on the backdrop. */
  onClose: () => void
}

/**
 * Dialog to add a driver (email, password and details) or edit one (details only). The form is
 * remounted each time it opens so it starts from the selected driver. Fields are validated on Save.
 *
 * @param props - See `DriverFormDialogProps`.
 * @returns The dialog, or nothing while closed.
 */
export function DriverFormDialog(props: DriverFormDialogProps) {
  if (!props.open) return null
  return <DriverForm key={props.driver?.id ?? 'new'} {...props} />
}

/** Names of the form fields. */
type Field = 'email' | 'password' | 'name' | 'phone' | 'licenceNo'

/** The form body; mounted only while the dialog is open so its state resets on each open. */
function DriverForm({ driver, saving, error, onCreate, onUpdate, onClose }: DriverFormDialogProps) {
  const isNew = driver === null
  const [values, setValues] = useState<Record<Field, string>>({
    email: '',
    password: '',
    name: driver?.name ?? '',
    phone: driver?.phone ?? '',
    licenceNo: driver?.licenceNo ?? '',
  })
  const [errors, setErrors] = useState<Partial<Record<Field, string>>>({})

  const set = (field: Field) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setValues((v) => ({ ...v, [field]: e.target.value }))

  const validate = () => {
    const found: Partial<Record<Field, string>> = {}
    if (isNew) {
      if (!EMAIL_PATTERN.test(values.email.trim())) found.email = 'Enter a valid email.'
      if (values.password.length < MIN_PASSWORD)
        found.password = `Password must be at least ${MIN_PASSWORD} characters.`
    }
    if (!values.name.trim()) found.name = 'Name is required.'
    if (!values.phone.trim()) found.phone = 'Phone is required.'
    if (!values.licenceNo.trim()) found.licenceNo = 'Licence number is required.'
    setErrors(found)
    return Object.keys(found).length === 0
  }

  const submit = () => {
    if (!validate()) return
    const details = {
      name: values.name.trim(),
      phone: values.phone.trim(),
      licenceNo: values.licenceNo.trim(),
    }
    if (isNew) onCreate({ email: values.email.trim(), password: values.password, ...details })
    else onUpdate(details)
  }

  const field = (name: Field, label: string, type = 'text') => (
    <TextField
      label={label}
      type={type}
      value={values[name]}
      onChange={set(name)}
      error={Boolean(errors[name])}
      helperText={errors[name]}
      required
    />
  )

  return (
    <Dialog open onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>{isNew ? 'Add driver' : 'Edit driver'}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          {isNew && field('email', 'Email', 'email')}
          {isNew && field('password', 'Password', 'password')}
          {field('name', 'Name')}
          {field('phone', 'Phone')}
          {field('licenceNo', 'Licence number')}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={saving}>
          Save
        </Button>
      </DialogActions>
    </Dialog>
  )
}
