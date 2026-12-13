import Alert from '@mui/material/Alert'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import { useState } from 'react'
import type { Place, RideRequest, RideResponse } from '../../contracts/api'
import { PlaceField } from './PlaceField'

interface RideFormDialogProps {
  open: boolean
  ride: RideResponse | null
  saving: boolean
  error: string | null
  onSave: (request: RideRequest) => void
  onClose: () => void
}

export function RideFormDialog(props: RideFormDialogProps) {
  if (!props.open) return null
  return <RideForm key={props.ride?.id ?? 'new'} {...props} />
}

function RideForm({ ride, saving, error, onSave, onClose }: RideFormDialogProps) {
  const [origin, setOrigin] = useState<Place | null>(ride?.origin ?? null)
  const [destination, setDestination] = useState<Place | null>(ride?.destination ?? null)

  const canSave = origin !== null && destination !== null && !saving

  const submit = () => {
    if (!origin || !destination) return
    onSave({ origin, destination })
  }

  return (
    <Dialog open onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>{ride ? 'Edit ride' : 'New ride'}</DialogTitle>
      <DialogContent>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {error && <Alert severity="error">{error}</Alert>}
          <PlaceField label="Origin" value={origin} onChange={setOrigin} />
          <PlaceField label="Destination" value={destination} onChange={setDestination} />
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
