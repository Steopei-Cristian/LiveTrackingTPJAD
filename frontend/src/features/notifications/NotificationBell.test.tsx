import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { NotificationListResponse, NotificationResponse } from '../../contracts/api'
import { fakeToken } from '../../test/tokens'
import { NotificationBell } from './NotificationBell'

let emit: ((n: NotificationResponse) => void) | undefined
const stop = vi.fn()

vi.mock('./notificationConnection', () => ({
  startNotificationConnection: (_session: unknown, onNotification: (n: NotificationResponse) => void) => {
    emit = onNotification
    return stop
  },
}))

const ago = (ms: number) => new Date(Date.now() - ms).toISOString()

const completed: NotificationResponse = {
  id: 'n1',
  type: 'RIDE_COMPLETED',
  rideId: 'r1',
  vehicleId: 'v1',
  title: 'Ride completed',
  body: 'Andrei Pop · CJ-02-TRK · Str. Fabricii → Piața Mărăști',
  createdAt: ago(3 * 60_000 + 5_000),
  read: false,
}

const started: NotificationResponse = {
  id: 'n2',
  type: 'RIDE_STARTED',
  rideId: 'r2',
  vehicleId: 'v2',
  title: 'Ride started',
  body: 'Maria Ionescu · CJ-03-TRK · Depot → Airport',
  createdAt: ago(2 * 3600_000 + 5_000),
  read: false,
}

const live: NotificationResponse = {
  id: 'n3',
  type: 'RIDE_STARTED',
  rideId: 'r3',
  vehicleId: 'v3',
  title: 'Ride started',
  body: 'Live Driver · CJ-09-TRK · North → South',
  createdAt: new Date().toISOString(),
  read: false,
}

let list: NotificationListResponse
let fetchMock: ReturnType<typeof vi.fn>

function Probe() {
  const location = useLocation()
  return <div data-testid="location">{location.pathname + location.search}</div>
}

function renderBell() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/map']}>
        <NotificationBell />
        <Probe />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

function postsTo(path: string) {
  return fetchMock.mock.calls.filter(
    ([input, init]) => init?.method === 'POST' && new URL(String(input)).pathname === path,
  )
}

beforeEach(() => {
  emit = undefined
  stop.mockClear()
  saveToken(fakeToken('DISPATCHER'))
  list = { unreadCount: 2, notifications: [completed, started] }
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const path = new URL(String(input)).pathname
    const method = init?.method ?? 'GET'
    if (method === 'GET' && path === '/api/notifications') return Response.json(list)
    if (method === 'POST' && path === '/api/notifications/read-all') return new Response(null, { status: 204 })
    if (method === 'POST' && path.endsWith('/read')) return Response.json({ ...completed, read: true })
    return new Response('{}', { status: 404 })
  })
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => vi.unstubAllGlobals())

describe('NotificationBell', () => {
  it('shows the unread count from the API', async () => {
    renderBell()

    expect(await screen.findByText('2')).toBeInTheDocument()
  })

  it('raises the count and shows a toast when a live notification arrives', async () => {
    renderBell()
    await screen.findByText('2')
    await waitFor(() => expect(emit).toBeDefined())

    act(() => emit!(live))

    expect(await screen.findByText('3')).toBeInTheDocument()
    expect(await screen.findByText('Ride started')).toBeInTheDocument()
    expect(screen.getByText(live.body)).toBeInTheDocument()
  })

  it('marks the notification read and opens the map when the toast is clicked', async () => {
    const user = userEvent.setup({ delay: null })
    renderBell()
    await screen.findByText('2')
    await waitFor(() => expect(emit).toBeDefined())
    act(() => emit!(live))

    await user.click(await screen.findByText(live.body))

    await waitFor(() => expect(postsTo('/api/notifications/n3/read')).toHaveLength(1))
    expect(screen.getByTestId('location')).toHaveTextContent('/map?vehicle=v3')
  })

  it('does not add a live notification that is already in the list', async () => {
    renderBell()
    await screen.findByText('2')
    await waitFor(() => expect(emit).toBeDefined())

    act(() => emit!(completed))

    expect(screen.getByText('2')).toBeInTheDocument()
    expect(screen.queryByText('3')).not.toBeInTheDocument()
  })

  it('lists the cards with their bodies and relative times', async () => {
    const user = userEvent.setup({ delay: null })
    renderBell()
    await screen.findByText('2')

    await user.click(screen.getByRole('button', { name: 'Notifications' }))

    expect(await screen.findByText(completed.body)).toBeInTheDocument()
    expect(screen.getByText(started.body)).toBeInTheDocument()
    expect(screen.getByText('3 min ago')).toBeInTheDocument()
    expect(screen.getByText('2 h ago')).toBeInTheDocument()
  })

  it('marks a card read and opens the ride when it is clicked', async () => {
    const user = userEvent.setup({ delay: null })
    renderBell()
    await screen.findByText('2')
    await user.click(screen.getByRole('button', { name: 'Notifications' }))

    await user.click(await screen.findByText(completed.body))

    await waitFor(() => expect(postsTo('/api/notifications/n1/read')).toHaveLength(1))
    expect(screen.getByTestId('location')).toHaveTextContent('/rides?view=r1')
  })

  it('opens the live map on the truck for a started ride', async () => {
    const user = userEvent.setup({ delay: null })
    renderBell()
    await screen.findByText('2')
    await user.click(screen.getByRole('button', { name: 'Notifications' }))

    await user.click(await screen.findByText(started.body))

    expect(screen.getByTestId('location')).toHaveTextContent('/map?vehicle=v2')
    await waitFor(() => expect(postsTo('/api/notifications/n2/read')).toHaveLength(1))
  })

  it('marks everything read and hides the badge', async () => {
    const user = userEvent.setup({ delay: null })
    renderBell()
    await screen.findByText('2')
    await user.click(screen.getByRole('button', { name: 'Notifications' }))

    await user.click(await screen.findByRole('button', { name: 'Mark all read' }))

    await waitFor(() => expect(postsTo('/api/notifications/read-all')).toHaveLength(1))
    await waitFor(() => expect(document.querySelector('.MuiBadge-badge')).toHaveClass('MuiBadge-invisible'))
  })

  it('says so when there are no notifications', async () => {
    list = { unreadCount: 0, notifications: [] }
    const user = userEvent.setup({ delay: null })
    renderBell()
    await waitFor(() => expect(fetchMock).toHaveBeenCalled())

    await user.click(screen.getByRole('button', { name: 'Notifications' }))

    expect(await screen.findByText('No notifications yet.')).toBeInTheDocument()
  })

  it('closes its connection when it unmounts', async () => {
    const { unmount } = renderBell()
    await waitFor(() => expect(emit).toBeDefined())

    unmount()

    expect(stop).toHaveBeenCalled()
  })
})
