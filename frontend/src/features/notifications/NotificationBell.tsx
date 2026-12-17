import NotificationsNoneRoundedIcon from '@mui/icons-material/NotificationsNoneRounded'
import Badge from '@mui/material/Badge'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import IconButton from '@mui/material/IconButton'
import Popover from '@mui/material/Popover'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { paths } from '../../app/paths'
import type { NotificationResponse } from '../../contracts/api'
import { NotificationCard } from './NotificationCard'
import { NotificationToast } from './NotificationToast'
import { useMarkAllRead, useMarkRead, useNotifications } from './notificationsApi'
import { useNotificationFeed } from './useNotificationFeed'

// Where a notification leads: the map (focused on the truck) for a started ride, the ride's detail dialog otherwise.
function destinationOf(notification: NotificationResponse): string {
  if (notification.type === 'RIDE_STARTED') {
    return notification.vehicleId
      ? `${paths.map}?vehicle=${encodeURIComponent(notification.vehicleId)}`
      : paths.map
  }
  return `${paths.rides}?view=${encodeURIComponent(notification.rideId)}`
}

/**
 * Dispatcher notification bell in the top bar: unread badge, card list, live toast. It loads the list
 * with `useNotifications`, listens for live notifications with `useNotificationFeed`, and opening a
 * notification marks it read and navigates to the map or the ride. Takes no props.
 *
 * @returns the bell button, its popover and the toast.
 */
export function NotificationBell() {
  const navigate = useNavigate()
  const notifications = useNotifications()
  const markRead = useMarkRead()
  const markAllRead = useMarkAllRead()
  const { latest, dismiss } = useNotificationFeed()
  const [anchor, setAnchor] = useState<HTMLElement | null>(null)

  const unreadCount = notifications.data?.unreadCount ?? 0
  const items = notifications.data?.notifications ?? []

  const open = (notification: NotificationResponse) => {
    if (!notification.read) markRead.mutate(notification.id)
    setAnchor(null)
    dismiss()
    navigate(destinationOf(notification))
  }

  return (
    <>
      <IconButton
        aria-label="Notifications"
        onClick={(e) => setAnchor(e.currentTarget)}
        sx={{ color: anchor ? 'primary.main' : 'text.secondary', bgcolor: anchor ? 'action.selected' : undefined }}
      >
        <Badge badgeContent={unreadCount} color="error">
          <NotificationsNoneRoundedIcon />
        </Badge>
      </IconButton>

      <Popover
        open={anchor !== null}
        anchorEl={anchor}
        onClose={() => setAnchor(null)}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }}
        transformOrigin={{ vertical: 'top', horizontal: 'right' }}
        slotProps={{ paper: { sx: { mt: 1 } } }}
      >
        <Box sx={{ width: 400, maxWidth: 'calc(100vw - 24px)', maxHeight: 540, overflow: 'auto', p: 1.5 }}>
          <Stack direction="row" sx={{ alignItems: 'center', justifyContent: 'space-between', mb: 1.25, pl: 0.5 }}>
            <Typography variant="h6" component="h2">
              Notifications
            </Typography>
            <Button size="small" disabled={unreadCount === 0} onClick={() => markAllRead.mutate()}>
              Mark all read
            </Button>
          </Stack>
          {items.length === 0 ? (
            <Box sx={{ py: 4, textAlign: 'center' }}>
              <Typography sx={{ fontWeight: 600 }}>No notifications yet.</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                Rides that start or finish will show up here.
              </Typography>
            </Box>
          ) : (
            <Stack spacing={1}>
              {items.map((notification) => (
                <NotificationCard key={notification.id} notification={notification} onOpen={open} />
              ))}
            </Stack>
          )}
        </Box>
      </Popover>

      <NotificationToast notification={latest} onOpen={open} onClose={dismiss} />
    </>
  )
}
