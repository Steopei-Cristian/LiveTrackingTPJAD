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

// Props of RideFormDialog.
interface RideFormDialogProps {
  /** Whether the dialog is shown. */
  open: boolean
  /** The ride to edit, or null to create a new one. */
  ride: RideResponse | null
  /** True while the save request is in flight; disables Save. */
  saving: boolean
  /** Server error message to show on the preview step, or null. */
  error: string | null
  /** Called with the origin and destination when Save is clicked on the preview step. */
  onSave: (request: RideRequest) => void
  /** Called when the dialog is cancelled or dismissed. */
  onClose: () => void
}

/**
 * Two-step dialog for creating or editing a ride: first pick the origin and destination, then preview
 * the driving route (fetched from Mapbox with `fetchRoutePreview`) and save. The form state resets when
 * the dialog opens for a different ride.
 *
 * @param props see the props type above: `open`, `ride`, `saving`, `error`, `onSave`, `onClose`.
 * @returns the dialog, or null when closed.
 */
export function RideFormDialog(props: RideFormDialogProps) {
  if (!props.open) return null
  return <RideForm key={props.ride?.id ?? 'new'} {...props} />
}

// The form itself, mounted per ride (keyed by ride id, or "new") so its state resets between rides.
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

// Props of RoutePreviewStep.
interface RoutePreviewStepProps {
  origin: Place
  destination: Place
  serverError: string | null
  saving: boolean
  onBack: () => void
  onSave: () => void
}

// Second step: loads and draws the route preview; Save stays disabled until the preview has loaded.
function RoutePreviewStep({ origin, destination, serverError, saving, onBack, onSave }: RoutePreviewStepProps) {
  const preview = useQuery({
    queryKey: ['route-preview', origin.lat, origin.lon, destination.lat, destination.lon],
    queryFn: () => fetchRoutePreview(origin, destination),
    // A failed preview is reported at once and a loaded one never goes stale: the same two points always give the same route.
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
