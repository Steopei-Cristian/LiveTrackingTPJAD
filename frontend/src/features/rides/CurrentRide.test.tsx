import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { RideResponse } from '../../contracts/api'
import { DriverRidePage } from '../../pages/DriverRidePage'
import { fakeToken } from '../../test/tokens'

vi.mock('../live/RideLiveMap', () => ({
  RideLiveMap: () => <div data-testid="ride-map" />,
}))

type Handler = (init: RequestInit | undefined) => { status: number; body?: unknown }

const plannedRide: RideResponse = {
  id: 'r1',
  origin: { lat: 46.77, lon: 23.62, label: 'Cluj Depot' },
  destination: { lat: 46.78, lon: 23.64, label: 'Apahida Hub' },
  route: [
    { lat: 46.77, lon: 23.62 },
    { lat: 46.78, lon: 23.64 },
  ],
  distanceM: 5400,
  durationS: 600,
  status: 'PLANNED',
  vehicleId: 'v1',
  driverId: 'd1',
  createdAt: '2026-12-13T10:00:00Z',
  startedAt: null,
  completedAt: null,
}

const inProgressRide: RideResponse = {
  ...plannedRide,
  status: 'IN_PROGRESS',
  startedAt: '2026-12-13T10:15:00Z',
}

let routes: Record<string, Handler>
let fetchMock: ReturnType<typeof vi.fn>

function stubFetch() {
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${new URL(String(input)).pathname}`
    const handler = routes[key]
    if (!handler) {
      return new Response(JSON.stringify({ status: 404, message: 'No ride assigned.' }), {
        status: 404,
      })
    }
    const { status, body } = handler(init)
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal('fetch', fetchMock)
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <DriverRidePage />
    </QueryClientProvider>,
  )
}

describe('CurrentRide', () => {
  beforeEach(() => {
    saveToken(fakeToken('DRIVER'))
    routes = {}
    stubFetch()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('shows the empty state when nothing is assigned', async () => {
    routes['GET /api/rides/current'] = () => ({
      status: 404,
      body: { status: 404, message: 'No ride assigned.' },
    })
    renderPage()

    expect(await screen.findByText('No ride assigned.')).toBeInTheDocument()
  })

  it('shows the planned ride with a Start button', async () => {
    routes['GET /api/rides/current'] = () => ({ status: 200, body: plannedRide })
    renderPage()

    expect(await screen.findByText(/Cluj Depot/)).toBeInTheDocument()
    expect(screen.getByText(/Apahida Hub/)).toBeInTheDocument()
    expect(screen.getByText('5.4 km')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Start ride' })).toBeInTheDocument()
    expect(screen.getByTestId('ride-map')).toBeInTheDocument()
  })

  it('starts the ride and hides the button', async () => {
    const user = userEvent.setup({ delay: null })
    let current = plannedRide
    routes['GET /api/rides/current'] = () => ({ status: 200, body: current })
    routes['POST /api/rides/r1/start'] = () => {
      current = inProgressRide
      return { status: 200, body: inProgressRide }
    }
    renderPage()

    await user.click(await screen.findByRole('button', { name: 'Start ride' }))

    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Start ride' })).not.toBeInTheDocument(),
    )
    expect(screen.getByText('In progress')).toBeInTheDocument()
  })

  it('shows why a ride could not be started', async () => {
    const user = userEvent.setup({ delay: null })
    routes['GET /api/rides/current'] = () => ({ status: 200, body: plannedRide })
    routes['POST /api/rides/r1/start'] = () => ({
      status: 409,
      body: { status: 409, message: 'The truck is already on a ride.' },
    })
    renderPage()

    await user.click(await screen.findByRole('button', { name: 'Start ride' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('The truck is already on a ride.')
  })

  it('shows no Start button for a ride in progress', async () => {
    routes['GET /api/rides/current'] = () => ({ status: 200, body: inProgressRide })
    renderPage()

    expect(await screen.findByText('In progress')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Start ride' })).not.toBeInTheDocument()
  })
})
