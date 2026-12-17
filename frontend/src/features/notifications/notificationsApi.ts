import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { NotificationListResponse, NotificationResponse } from '../../contracts/api'

export const NOTIFICATIONS_KEY = ['notifications'] as const

const LIST_LIMIT = 50

export function useNotifications() {
  return useQuery({
    queryKey: NOTIFICATIONS_KEY,
    queryFn: () => api<NotificationListResponse>('/api/notifications'),
  })
}

export function useMarkRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<NotificationResponse>(`/api/notifications/${id}/read`, { method: 'POST' }),
    onSuccess: (_updated, id) => {
      queryClient.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, (list) => {
        if (!list) return list
        const wasUnread = list.notifications.some((n) => n.id === id && !n.read)
        return {
          unreadCount: wasUnread ? Math.max(0, list.unreadCount - 1) : list.unreadCount,
          notifications: list.notifications.map((n) => (n.id === id ? { ...n, read: true } : n)),
        }
      })
    },
  })
}

export function useMarkAllRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => api<void>('/api/notifications/read-all', { method: 'POST' }),
    onSuccess: () => {
      queryClient.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, (list) =>
        list ? { unreadCount: 0, notifications: list.notifications.map((n) => ({ ...n, read: true })) } : list,
      )
    },
  })
}

/**
 * Adds a live notification to the top of the cached list. Returns false and changes nothing when the
 * notification is already cached (for example it arrived just after the list was loaded). When the
 * list has not been loaded yet it is refetched instead, and the notification counts as new.
 */
export function addLiveNotification(queryClient: QueryClient, notification: NotificationResponse): boolean {
  const list = queryClient.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)
  if (!list) {
    void queryClient.invalidateQueries({ queryKey: NOTIFICATIONS_KEY })
    return true
  }
  if (list.notifications.some((n) => n.id === notification.id)) return false
  queryClient.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, {
    unreadCount: list.unreadCount + (notification.read ? 0 : 1),
    notifications: [notification, ...list.notifications].slice(0, LIST_LIMIT),
  })
  return true
}
