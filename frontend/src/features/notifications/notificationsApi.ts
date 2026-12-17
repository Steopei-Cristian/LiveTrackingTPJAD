import { useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { NotificationListResponse, NotificationResponse } from '../../contracts/api'

/** React Query key of the notification list; shared by the hooks below and by live updates. */
export const NOTIFICATIONS_KEY = ['notifications'] as const

// Same cap as the backend list, so live additions never grow the cached list past it.
const LIST_LIMIT = 50

/**
 * Fetches the dispatcher's most recent notifications with the unread count
 * (`GET /api/notifications`). React Query key: {@link NOTIFICATIONS_KEY}.
 *
 * @returns the query result; `data` is the `NotificationListResponse`. A failed request surfaces an `ApiError` as `error`.
 */
export function useNotifications() {
  return useQuery({
    queryKey: NOTIFICATIONS_KEY,
    queryFn: () => api<NotificationListResponse>('/api/notifications'),
  })
}

/**
 * Mutation that marks one notification as read (`POST /api/notifications/{id}/read`). On success it
 * patches the cached list in place instead of refetching: the item gets `read: true` and
 * `unreadCount` drops by one, but only if the item was unread.
 *
 * @returns the mutation; call `mutate(id)` with the notification id. Failures surface an `ApiError` as `error`.
 */
export function useMarkRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<NotificationResponse>(`/api/notifications/${id}/read`, { method: 'POST' }),
    onSuccess: (_updated, id) => {
      // Patch the cache; the unread count only decrements for an item that was actually unread, so a repeated click cannot go negative.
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

/**
 * Mutation that marks every notification as read (`POST /api/notifications/read-all`). On success it
 * patches the cached list: all items `read: true` and `unreadCount` 0.
 *
 * @returns the mutation; call `mutate()` without arguments. Failures surface an `ApiError` as `error`.
 */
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
 *
 * @param queryClient the client whose `NOTIFICATIONS_KEY` cache is patched.
 * @param notification the notification received over the live connection.
 * @returns true when the notification is new (show a toast), false when it was already cached.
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
