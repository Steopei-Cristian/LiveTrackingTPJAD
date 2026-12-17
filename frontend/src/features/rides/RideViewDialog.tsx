import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import Typography from '@mui/material/Typography'
import { formatDateTime } from '../../lib/dates'
import type { RideResponse } from '../../contracts/api'
import { DrivenPathKey } from '../../components/DrivenPathKey'
import { RideTrackView } from '../history/RideTrackView'

// Props of RideViewDialog.
interface RideViewDialogProps {
  /** The completed ride to show; the dialog renders nothing while null. */
  ride: RideResponse | null
  /** Truck and driver, shown under the title. */
  details?: string
  /** Called when the dialog is closed. */
  onClose: () => void
}

/**
 * Dialog showing a completed ride's planned route and the path that was driven (via `RideTrackView`),
 * with its completion date, distance and optional details.
 *
 * @param props the component props, `ride`: the completed ride, or null to render nothing; `details`: optional extra text such as the truck and driver; `onClose`: called when the dialog is closed.
 * @returns the dialog, or null when there is no ride.
 */
export function RideViewDialog({ ride, details, onClose }: RideViewDialogProps) {
  if (!ride) return null
  return (
    <Dialog open onClose={onClose} maxWidth="md" fullWidth>
      <DialogTitle>{ride.origin.label} → {ride.destination.label}</DialogTitle>
      <DialogContent>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', gap: 2, mb: 1.5 }}>
        <Typography variant="body2" color="text.secondary">
          {[
            formatDateTime(ride.completedAt ?? ride.createdAt),
            `${(ride.distanceM / 1000).toFixed(1)} km`,
            details,
          ].filter(Boolean).join(' · ')}
        </Typography>
        <DrivenPathKey />
        </Box>
        <Box sx={{ borderRadius: '12px', overflow: 'hidden', border: 1, borderColor: 'divider' }}>
          <RideTrackView ride={ride} height={480} />
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  )
}
