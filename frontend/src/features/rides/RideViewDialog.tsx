import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Typography from '@mui/material/Typography'
import type { RideResponse } from '../../contracts/api'
import { RideTrackView } from '../history/RideTrackView'

interface RideViewDialogProps {
  ride: RideResponse | null
  /** Truck and driver, shown under the title. */
  details?: string
  onClose: () => void
}

/** A completed ride as the driver sees it in History: planned route and driven path. */
export function RideViewDialog({ ride, details, onClose }: RideViewDialogProps) {
  if (!ride) return null
  return (
    <Dialog open onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>{ride.origin.label} → {ride.destination.label}</DialogTitle>
      <DialogContent>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
          {[
            new Date(ride.completedAt ?? ride.createdAt).toLocaleString(),
            `${(ride.distanceM / 1000).toFixed(1)} km`,
            details,
          ].filter(Boolean).join(' · ')}
        </Typography>
        <RideTrackView ride={ride} height={480} />
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  )
}
