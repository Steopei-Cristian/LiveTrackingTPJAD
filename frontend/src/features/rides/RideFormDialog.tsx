import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Stack from '@mui/material/Stack'
import Step from '@mui/material/Step'
import StepLabel from '@mui/material/StepLabel'
import Stepper from '@mui/material/Stepper'
import Typography from '@mui/material/Typography'
import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import type { Place, RideRequest, RideResponse } from '../../contracts/api'
import { MapCanvas } from '../map/MapCanvas'
import { fetchRoutePreview } from './directions'
import { PlaceField } from './PlaceField'

/** Fixed so a long route zooms the preview out instead of resizing the dialog. */
const PREVIEW_HEIGHT = 360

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
  const [step, setStep] = useState<'places' | 'preview'>('places')

  const bothSet = origin !== null && destination !== null

  return (
    <Dialog open onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>{ride ? 'Edit ride' : 'New ride'}</DialogTitle>
      <DialogContent>
        <Stepper activeStep={step === 'places' ? 0 : 1} sx={{ mb: 3, maxWidth: 360 }}>
          <Step><StepLabel>Places</StepLabel></Step>
          <Step><StepLabel>Preview</StepLabel></Step>
        </Stepper>
        {step === 'places' || !origin || !destination ? (
          <Stack spacing={2.5}>
            <PlaceField label="Origin" value={origin} onChange={setOrigin} />
            <PlaceField label="Destination" value={destination} onChange={setDestination} />
          </Stack>
        ) : (
          <RoutePreviewStep
            origin={origin}
            destination={destination}
            serverError={error}
            saving={saving}
            onBack={() => setStep('places')}
            onSave={() => onSave({ origin, destination })}
          />
        )}
      </DialogContent>
      {step === 'places' && (
        <DialogActions>
          <Button onClick={onClose}>Cancel</Button>
          <Button variant="contained" onClick={() => setStep('preview')} disabled={!bothSet}>
            Next
          </Button>
        </DialogActions>
      )}
    </Dialog>
  )
}

interface RoutePreviewStepProps {
  origin: Place
  destination: Place
  serverError: string | null
  saving: boolean
  onBack: () => void
  onSave: () => void
}

function RoutePreviewStep({ origin, destination, serverError, saving, onBack, onSave }: RoutePreviewStepProps) {
  const preview = useQuery({
    queryKey: ['route-preview', origin.lat, origin.lon, destination.lat, destination.lon],
    queryFn: () => fetchRoutePreview(origin, destination),
    retry: false,
    staleTime: Infinity,
  })

  return (
    <>
      <Stack spacing={1.5}>
        {serverError && <Alert severity="error">{serverError}</Alert>}
        <Typography variant="subtitle1" component="p">
          {origin.label} → {destination.label}
        </Typography>
        {preview.data && (
          <Typography variant="body2" color="text.secondary">
            {(preview.data.distanceM / 1000).toFixed(1)} km · about {Math.max(1, Math.round(preview.data.durationS / 60))} min
          </Typography>
        )}
        {preview.error && <Alert severity="error">{preview.error.message}</Alert>}
        <Box sx={{ height: PREVIEW_HEIGHT, display: 'flex', alignItems: 'center', justifyContent: 'center', bgcolor: 'background.default', border: 1, borderColor: 'divider', borderRadius: '12px', overflow: 'hidden' }}>
          {preview.isPending ? (
            <CircularProgress aria-label="Loading route" />
          ) : preview.data ? (
            <Box sx={{ width: '100%', height: '100%' }}>
              <MapCanvas route={preview.data.route} height={PREVIEW_HEIGHT} />
            </Box>
          ) : null}
        </Box>
      </Stack>
      <DialogActions sx={{ px: 0, pb: 0, pt: 2 }}>
        <Button onClick={onBack}>Back</Button>
        <Button variant="contained" onClick={onSave} disabled={!preview.data || saving}>
          Save
        </Button>
      </DialogActions>
    </>
  )
}
