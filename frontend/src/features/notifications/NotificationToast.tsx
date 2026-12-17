import Slide, { type SlideProps } from '@mui/material/Slide'
import Snackbar from '@mui/material/Snackbar'
import type { NotificationResponse } from '../../contracts/api'
import { color, radius, shadow } from '../../theme/tokens'
import { NotificationCard } from './NotificationCard'

// Props of NotificationToast.
interface Props {
  /** The notification to show; null hides the toast. */
  notification: NotificationResponse | null
  /** Called with the notification when its card is clicked. */
  onOpen: (notification: NotificationResponse) => void
  /** Called when the toast times out or is dismissed (not on click-away). */
  onClose: () => void
}

// Slide transition that enters from the right edge.
function SlideFromRight(props: SlideProps) {
  return <Slide {...props} direction="left" />
}

/**
 * The newest live notification, sliding in from the right for about five seconds. It sits below the
 * top bar so the bell stays visible and clickable.
 *
 * @param props the component props, `notification`: the notification to show, or null when hidden; `onOpen`: called when the toast card is clicked; `onClose`: called after the 5 s auto-hide or on dismissal.
 * @returns the snackbar.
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
