import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import { PointPickerMap } from '../../components/PointPickerMap'
import type { LatLon, VehicleRequest, VehicleResponse } from '../../contracts/api'

/** Props of {@link VehicleFormDialog}. */
interface VehicleFormDialogProps {
  /** Whether the dialog is shown. */
  open: boolean
  /** The vehicle to edit, or null to add a new one. */
  vehicle: VehicleResponse | null
  /** True while the save request runs; disables the Save button. */
  saving: boolean
  /** Message of a failed save, shown above the fields; null for none. */
  error: string | null
  /** Called with the trimmed plate and model and the picked depot when the form is saved. */
  onSave: (request: VehicleRequest) => void
  /** Called on Cancel, Escape or a click on the backdrop. */
  onClose: () => void
}

/**
 * Dialog to add or edit a vehicle: plate, model and a depot picked by clicking the map. Save is
 * enabled once all three are set.
 *
 * @param props - See `VehicleFormDialogProps`.
 * @returns The dialog, or nothing while closed.
 */
export function VehicleFormDialog(props: VehicleFormDialogProps) {
  // Remount the form each time the dialog opens so it starts from the selected vehicle.
  if (!props.open) return null
  return <VehicleForm key={props.vehicle?.id ?? 'new'} {...props} />
}

/** The form body; mounted only while the dialog is open so its state resets on each open. */
function VehicleForm({ vehicle, saving, error, onSave, onClose }: VehicleFormDialogProps) {
  const [plate, setPlate] = useState(vehicle?.plate ?? '')
  const [model, setModel] = useState(vehicle?.model ?? '')
  const [depot, setDepot] = useState<LatLon | null>(
    vehicle ? { lat: vehicle.depotLat, lon: vehicle.depotLon } : null,
  )

  const canSave = plate.trim() !== '' && model.trim() !== '' && depot !== null && !saving

  const submit = () => {
    if (!depot) return
    onSave({ plate: plate.trim(), model: model.trim(), depotLat: depot.lat, depotLon: depot.lon })
  }

  return (
    <Dialog open onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>{vehicle ? 'Edit vehicle' : 'Add vehicle'}</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField label="Plate" value={plate} onChange={(e) => setPlate(e.target.value)} required />
          <TextField label="Model" value={model} onChange={(e) => setModel(e.target.value)} required />
          <Typography variant="body2" color="text.secondary">
            {depot
              ? `Depot: ${depot.lat.toFixed(4)}, ${depot.lon.toFixed(4)}`
              : 'Click the map to pick the depot.'}
          </Typography>
          <PointPickerMap value={depot} onChange={setDepot} />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button variant="contained" onClick={submit} disabled={!canSave}>
          Save
        </Button>
      </DialogActions>
    </Dialog>
  )
}
