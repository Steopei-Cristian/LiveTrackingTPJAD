import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { getSession } from '../../auth/session'
import type { NotificationResponse } from '../../contracts/api'
import { startNotificationConnection } from './notificationConnection'
import { addLiveNotification } from './notificationsApi'

/**
 * Keeps a STOMP connection for the signed-in dispatcher and adds live notifications to the cached
 * list. Exposes the latest new one so it can be shown as a toast. Nothing is connected for drivers
 * or when logged out. The connection is closed when the hook unmounts or the session changes.
 *
 * @returns `latest`: the newest notification not already in the cache, or null; `dismiss`: clears `latest`.
 */
export function useNotificationFeed() {
  const queryClient = useQueryClient()
  const session = getSession()
  const token = session?.token
  const role = session?.role
  const userId = session?.userId
  const [latest, setLatest] = useState<NotificationResponse | null>(null)

  useEffect(() => {
    if (!token || !userId || role !== 'DISPATCHER') return
    return startNotificationConnection({ token, userId, role, expiresAt: 0 }, (notification) => {
      if (addLiveNotification(queryClient, notification)) setLatest(notification)
    })
  }, [queryClient, token, role, userId])

  return {
    /** The newest live notification not already cached, or null. */
    latest,
    /** Clears `latest`, hiding the toast. */
    dismiss: () => setLatest(null),
  }
}
