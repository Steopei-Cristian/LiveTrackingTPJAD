import FlagIcon from '@mui/icons-material/Flag'
import PlayArrowIcon from '@mui/icons-material/PlayArrow'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Card from '@mui/material/Card'
import CardActionArea from '@mui/material/CardActionArea'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import type { NotificationResponse } from '../../contracts/api'
import { timeAgo } from './timeAgo'

interface Props {
  notification: NotificationResponse
  onOpen: (notification: NotificationResponse) => void
}

/** Phone-style notification card: type icon, bold title, body and relative time. Unread cards are highlighted. */
export function NotificationCard({ notification, onOpen }: Props) {
  const [now] = useState(() => new Date())
  const started = notification.type === 'RIDE_STARTED'
  return (
    <Card
      elevation={0}
      sx={{
        borderRadius: 3,
        border: 1,
        borderColor: 'divider',
        bgcolor: notification.read ? 'background.paper' : 'action.selected',
      }}
    >
      <CardActionArea
        onClick={() => onOpen(notification)}
        sx={{ display: 'flex', alignItems: 'flex-start', gap: 1.5, p: 1.5, justifyContent: 'flex-start' }}
      >
        <Avatar sx={{ bgcolor: started ? 'success.main' : 'primary.main', width: 36, height: 36 }}>
          {started ? <PlayArrowIcon fontSize="small" /> : <FlagIcon fontSize="small" />}
        </Avatar>
        <Box sx={{ minWidth: 0, flex: 1 }}>
          <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
            {notification.title}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {notification.body}
          </Typography>
          <Typography variant="caption" color="text.secondary">
            {timeAgo(notification.createdAt, now)}
          </Typography>
        </Box>
      </CardActionArea>
    </Card>
  )
}
