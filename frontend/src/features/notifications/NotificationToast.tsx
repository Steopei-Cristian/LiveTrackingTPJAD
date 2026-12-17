import Slide, { type SlideProps } from '@mui/material/Slide'
import Snackbar from '@mui/material/Snackbar'
import type { NotificationResponse } from '../../contracts/api'
import { color, radius, shadow } from '../../theme/tokens'
import { NotificationCard } from './NotificationCard'

interface Props {
  notification: NotificationResponse | null
  onOpen: (notification: NotificationResponse) => void
  onClose: () => void
}

function SlideFromRight(props: SlideProps) {
  return <Slide {...props} direction="left" />
}

/**
 * The newest live notification, sliding in from the right for about five seconds. It sits below the
 * top bar so the bell stays visible and clickable.
 */
export function NotificationToast({ notification, onOpen, onClose }: Props) {
  return (
    <Snackbar
      open={notification !== null}
      onClose={(_event, reason) => {
        if (reason !== 'clickaway') onClose()
      }}
      autoHideDuration={5000}
      anchorOrigin={{ vertical: 'top', horizontal: 'right' }}
      slots={{ transition: SlideFromRight }}
      sx={{ top: { xs: 72, sm: 76 }, right: { xs: 12, sm: 20 } }}
    >
      <div
        style={{ width: 360, maxWidth: 'calc(100vw - 24px)', borderRadius: radius.lg, boxShadow: shadow.floating, background: color.paper }}
      >
        {notification && <NotificationCard notification={notification} onOpen={onOpen} floating />}
      </div>
    </Snackbar>
  )
}
