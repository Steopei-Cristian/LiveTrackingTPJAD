import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, renderHook, waitFor } from '@testing-library/react'
import type { ReactNode } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { NotificationListResponse, NotificationResponse } from '../../contracts/api'
import { fakeToken } from '../../test/tokens'
import {
  NOTIFICATIONS_KEY,
  addLiveNotification,
  useMarkAllRead,
  useMarkRead,
  useNotifications,
} from './notificationsApi'

function make(id: string, read = false): NotificationResponse {
  return {
    id,
    type: 'RIDE_COMPLETED',
    rideId: `ride-${id}`,
    vehicleId: 'v1',
    title: 'Ride completed',
    body: `body ${id}`,
    createdAt: '2026-12-16T14:05:01Z',
    read,
  }
}

let fetchMock: ReturnType<typeof vi.fn>

function setup(list: NotificationListResponse) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const path = new URL(String(input)).pathname
    const method = init?.method ?? 'GET'
    if (method === 'GET' && path === '/api/notifications') return Response.json(list)
    if (method === 'POST' && path.endsWith('/read-all')) return new Response(null, { status: 204 })
    if (method === 'POST' && path.endsWith('/read')) return Response.json({ ...make('x'), read: true })
    return new Response('{}', { status: 404 })
  })
  vi.stubGlobal('fetch', fetchMock)
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={client}>{children}</QueryClientProvider>
  )
  return { client, wrapper }
}

beforeEach(() => saveToken(fakeToken('DISPATCHER')))
afterEach(() => vi.unstubAllGlobals())

describe('notifications api', () => {
  it('loads the list', async () => {
    const { wrapper } = setup({ unreadCount: 1, notifications: [make('a')] })
    const { result } = renderHook(() => useNotifications(), { wrapper })

    await waitFor(() => expect(result.current.data?.unreadCount).toBe(1))
    expect(result.current.data?.notifications[0].id).toBe('a')
  })

  it('marks one notification read and decrements the unread count', async () => {
    const { client, wrapper } = setup({ unreadCount: 2, notifications: [make('a'), make('b')] })
    const list = renderHook(() => useNotifications(), { wrapper })
    await waitFor(() => expect(list.result.current.data).toBeDefined())
    const mutation = renderHook(() => useMarkRead(), { wrapper })

    await act(() => mutation.result.current.mutateAsync('a'))

    const cached = client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!
    expect(cached.unreadCount).toBe(1)
    expect(cached.notifications.map((n) => n.read)).toEqual([true, false])
    const post = fetchMock.mock.calls.find(([, init]) => init?.method === 'POST')!
    expect(new URL(String(post[0])).pathname).toBe('/api/notifications/a/read')
  })

  it('does not decrement the unread count for an already-read notification', async () => {
    const { client, wrapper } = setup({ unreadCount: 1, notifications: [make('a', true), make('b')] })
    const list = renderHook(() => useNotifications(), { wrapper })
    await waitFor(() => expect(list.result.current.data).toBeDefined())
    const mutation = renderHook(() => useMarkRead(), { wrapper })

    await act(() => mutation.result.current.mutateAsync('a'))

    expect(client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!.unreadCount).toBe(1)
  })

  it('marks everything read', async () => {
    const { client, wrapper } = setup({ unreadCount: 2, notifications: [make('a'), make('b')] })
    const list = renderHook(() => useNotifications(), { wrapper })
    await waitFor(() => expect(list.result.current.data).toBeDefined())
    const mutation = renderHook(() => useMarkAllRead(), { wrapper })

    await act(() => mutation.result.current.mutateAsync())

    const cached = client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!
    expect(cached.unreadCount).toBe(0)
    expect(cached.notifications.every((n) => n.read)).toBe(true)
  })
})

describe('addLiveNotification', () => {
  it('puts the notification first and raises the unread count', () => {
    const client = new QueryClient()
    client.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, { unreadCount: 1, notifications: [make('a')] })

    expect(addLiveNotification(client, make('b'))).toBe(true)

    const cached = client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!
    expect(cached.unreadCount).toBe(2)
    expect(cached.notifications.map((n) => n.id)).toEqual(['b', 'a'])
  })

  it('does nothing for an id that is already cached', () => {
    const client = new QueryClient()
    client.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, { unreadCount: 1, notifications: [make('a')] })

    expect(addLiveNotification(client, make('a'))).toBe(false)

    const cached = client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!
    expect(cached.unreadCount).toBe(1)
    expect(cached.notifications).toHaveLength(1)
  })

  it('keeps at most 50 notifications', () => {
    const client = new QueryClient()
    const fifty = Array.from({ length: 50 }, (_, i) => make(`n${i}`))
    client.setQueryData<NotificationListResponse>(NOTIFICATIONS_KEY, { unreadCount: 50, notifications: fifty })

    addLiveNotification(client, make('new'))

    const cached = client.getQueryData<NotificationListResponse>(NOTIFICATIONS_KEY)!
    expect(cached.notifications).toHaveLength(50)
    expect(cached.notifications[0].id).toBe('new')
    expect(cached.notifications.at(-1)?.id).toBe('n48')
    expect(cached.unreadCount).toBe(51)
  })
})
