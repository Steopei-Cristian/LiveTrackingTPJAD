import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import List from '@mui/material/List'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import MenuItem from '@mui/material/MenuItem'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import type {
  AssignmentRequest,
  DriverResponse,
  RideResponse,
  SuggestedVehicleResponse,
  VehicleResponse,
} from '../../contracts/api'
import { FleetSymbol } from '../../components/FleetSymbol'
import { useSuggestedVehicles } from './ridesApi'

const MAX_SUGGESTIONS = 3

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
    <Dialog open onClose={onClose} maxWidth="sm" fullWidth>
      <DialogTitle>Assign truck and driver</DialogTitle>
      <DialogContent>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <SuggestedTrucks rideId={ride.id} selectedId={vehicleId} onSelect={setVehicleId} />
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

function SuggestedTrucks({
  rideId,
  selectedId,
  onSelect,
}: {
  rideId: string
  selectedId: string
  onSelect: (vehicleId: string) => void
}) {
  const suggestions = useSuggestedVehicles(rideId)

  return (
    <Stack spacing={1}>
      <Stack direction="row" spacing={1} sx={{ alignItems: 'baseline' }}>
        <Typography id="suggested-trucks-title" variant="subtitle2">
          Suggested trucks
        </Typography>
        <Typography variant="caption">free, nearest to the start</Typography>
      </Stack>
      {suggestions.isPending ? (
        <Typography variant="body2" color="text.secondary">
          Finding nearby trucks…
        </Typography>
      ) : suggestions.isError ? (
        <Alert severity="info">Suggestions are unavailable. You can still pick a truck.</Alert>
      ) : suggestions.data.length === 0 ? (
        <Typography variant="body2" color="text.secondary">
          No free trucks.
        </Typography>
      ) : (
        <List dense disablePadding aria-labelledby="suggested-trucks-title" sx={{ display: 'flex', flexDirection: 'column', gap: 0.5, p: 0.5, border: 1, borderColor: 'divider', borderRadius: '12px' }}>
          {suggestions.data.slice(0, MAX_SUGGESTIONS).map((s) => (
            <ListItemButton
              key={s.vehicleId}
              selected={s.vehicleId === selectedId}
              onClick={() => onSelect(s.vehicleId)}
              sx={{ gap: 1.5, py: 1 }}
            >
              <FleetSymbol state="free" title="" />
              <ListItemText primary={s.plate} slotProps={{ primary: { sx: { fontWeight: 600 } } }} />
              <Typography variant="body2" color="text.secondary" sx={{ fontVariantNumeric: 'tabular-nums' }}>
                {formatDistance(s)}
              </Typography>
            </ListItemButton>
          ))}
        </List>
      )}
    </Stack>
  )
}

function formatDistance({ distanceM }: SuggestedVehicleResponse): string {
  return distanceM === null ? 'Position unknown' : `${(distanceM / 1000).toFixed(1)} km`
}
