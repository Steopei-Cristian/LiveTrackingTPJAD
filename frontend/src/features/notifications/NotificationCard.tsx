import FlagRoundedIcon from '@mui/icons-material/FlagRounded'
import PlayArrowRoundedIcon from '@mui/icons-material/PlayArrowRounded'
import Box from '@mui/material/Box'
import ButtonBase from '@mui/material/ButtonBase'
import Typography from '@mui/material/Typography'
import { useState } from 'react'
import type { NotificationResponse } from '../../contracts/api'
import { color, motion, radius } from '../../theme/tokens'
import { timeAgo } from './timeAgo'

// Props of NotificationCard.
interface Props {
  /** The notification to render. */
  notification: NotificationResponse
  /** Called with the notification when the card is clicked. */
  onOpen: (notification: NotificationResponse) => void
  /** Drawn as a floating toast rather than a row in the list. */
  floating?: boolean
}

/**
 * Phone-style notification card: type icon, bold title, body and relative time. Unread cards are highlighted.
 * The relative time is computed once, when the card first renders.
 *
 * @param props the component props, `notification`: the notification to render; `onOpen`: called with the notification when the card is clicked; `floating`: true when drawn inside the toast: no unread highlight or dot.
 * @returns the clickable card.
 */
export function NotificationCard({ notification, onOpen, floating = false }: Props) {
  const [now] = useState(() => new Date())
  const started = notification.type === 'RIDE_STARTED'
  const unread = !notification.read
  return (
    <ButtonBase
      onClick={() => onOpen(notification)}
      sx={{
        width: '100%',
        display: 'flex',
        alignItems: 'flex-start',
        justifyContent: 'flex-start',
        gap: 1.5,
        p: 1.5,
        textAlign: 'left',
        borderRadius: `${radius.lg}px`,
        border: `1px solid ${unread && !floating ? color.blue100 : color.hairline}`,
        bgcolor: unread && !floating ? color.blue50 : color.paper,
        transition: `background-color ${motion.fast}ms ${motion.ease}, border-color ${motion.fast}ms ${motion.ease}, transform ${motion.fast}ms ${motion.ease}`,
        '&:hover': { borderColor: color.blue200, bgcolor: unread && !floating ? color.blue50 : color.ground },
        '&:active': { transform: 'scale(0.99)' },
      }}
    >
      <Box
        aria-hidden
        sx={{
          width: 36,
          height: 36,
          flexShrink: 0,
          borderRadius: '50%',
          display: 'grid',
          placeItems: 'center',
          bgcolor: started ? color.blue : color.successSoft,
          color: started ? color.paper : color.success,
          boxShadow: started ? `0 0 0 3px ${color.mintSoft}` : 'none',
        }}
      >
        {started ? <PlayArrowRoundedIcon fontSize="small" /> : <FlagRoundedIcon fontSize="small" />}
      </Box>
      <Box sx={{ minWidth: 0, flex: 1 }}>
        <Box sx={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', gap: 1 }}>
          <Typography variant="subtitle2" component="span" sx={{ fontWeight: 700, color: color.ink }}>
            {notification.title}
          </Typography>
          <Typography variant="caption" component="span" sx={{ whiteSpace: 'nowrap' }}>
            {timeAgo(notification.createdAt, now)}
          </Typography>
        </Box>
        <Typography variant="body2" color="text.secondary" component="p" sx={{ mt: 0.25 }}>
          {notification.body}
        </Typography>
      </Box>
      {unread && !floating && (
        <Box component="span" aria-label="Unread" role="img" sx={{ width: 8, height: 8, mt: 0.75, flexShrink: 0, borderRadius: '50%', bgcolor: color.blue }} />
      )}
    </ButtonBase>
  )
}
