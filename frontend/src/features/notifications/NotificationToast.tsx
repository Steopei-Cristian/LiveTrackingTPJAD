import Snackbar from '@mui/material/Snackbar'
import type { NotificationResponse } from '../../contracts/api'
import { NotificationCard } from './NotificationCard'

interface Props {
  notification: NotificationResponse | null
  onOpen: (notification: NotificationResponse) => void
  onClose: () => void
}

/** The newest live notification, sliding in at the top right for about five seconds. */
export function NotificationToast({ notification, onOpen, onClose }: Props) {
  return (
    <Snackbar
      open={notification !== null}
      onClose={(_event, reason) => {
        if (reason !== 'clickaway') onClose()
      }}
      autoHideDuration={5000}
      anchorOrigin={{ vertical: 'top', horizontal: 'right' }}
      sx={{ '& .MuiCard-root': { width: 340, maxWidth: '100%', bgcolor: 'background.paper', boxShadow: 6 } }}
    >
      <div>{notification && <NotificationCard notification={notification} onOpen={onOpen} />}</div>
    </Snackbar>
  )
}
