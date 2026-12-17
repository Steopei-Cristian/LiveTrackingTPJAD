import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogContentText from '@mui/material/DialogContentText'
import DialogTitle from '@mui/material/DialogTitle'

/** Props of {@link ConfirmDialog}. */
export interface ConfirmDialogProps {
  /** Whether the dialog is shown. */
  open: boolean
  /** Dialog heading. */
  title: string
  /** Question or warning shown in the body. */
  message: string
  /** Text of the red confirm button; defaults to "Confirm". */
  confirmLabel?: string
  /** Called when the user confirms. */
  onConfirm: () => void
  /** Called on Cancel, Escape or a click on the backdrop. */
  onCancel: () => void
}

/**
 * Modal yes/no dialog for destructive actions; the confirm button is red.
 *
 * @param props - See {@link ConfirmDialogProps}.
 * @returns The dialog element.
 */

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  onConfirm,
  onCancel,
}: ConfirmDialogProps) {
  return (
    <Dialog open={open} onClose={onCancel} maxWidth="xs" fullWidth>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <DialogContentText>{message}</DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={onCancel}>Cancel</Button>
        <Button onClick={onConfirm} color="error" variant="contained">
          {confirmLabel}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
