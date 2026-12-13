import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import { useState } from 'react'
import type {
  AssignmentRequest,
  DriverResponse,
  RideResponse,
  VehicleResponse,
} from '../../contracts/api'

interface AssignDialogProps {
  open: boolean
  ride: RideResponse | null
  vehicles: VehicleResponse[]
  drivers: DriverResponse[]
  saving: boolean
  error: string | null
  onAssign: (request: AssignmentRequest) => void
  onClose: () => void
}

export function AssignDialog(props: AssignDialogProps) {
  if (!props.open || !props.ride) return null
  return <AssignForm key={props.ride.id} {...props} ride={props.ride} />
}

function AssignForm({
  ride,
  vehicles,
  drivers,
  saving,
  error,
  onAssign,
  onClose,
}: Omit<AssignDialogProps, 'ride'> & { ride: RideResponse }) {
  const [vehicleId, setVehicleId] = useState(ride.vehicleId ?? '')
  const [driverId, setDriverId] = useState(ride.driverId ?? '')

  const canSave = vehicleId !== '' && driverId !== '' && !saving

  return (
    <Dialog open onClose={onClose} maxWidth="xs" fullWidth>
      <DialogTitle>Assign truck and driver</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <TextField
            select
            label="Truck"
            value={vehicleId}
            onChange={(e) => setVehicleId(e.target.value)}
            fullWidth
          >
            {vehicles.map((v) => (
              <MenuItem key={v.id} value={v.id}>
                {v.plate} — {v.model}
                {v.free ? '' : ' (on a ride)'}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            select
            label="Driver"
            value={driverId}
            onChange={(e) => setDriverId(e.target.value)}
            fullWidth
          >
            {drivers.map((d) => (
              <MenuItem key={d.id} value={d.id}>
                {d.name}
                {d.free ? '' : ' (on a ride)'}
              </MenuItem>
            ))}
          </TextField>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Cancel</Button>
        <Button
          variant="contained"
          onClick={() => onAssign({ vehicleId, driverId })}
          disabled={!canSave}
        >
          Save
        </Button>
      </DialogActions>
    </Dialog>
  )
}
