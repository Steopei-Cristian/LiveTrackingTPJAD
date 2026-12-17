import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { DriverResponse, RideResponse, VehicleResponse } from '../../contracts/api'
import { RidesPage } from '../../pages/RidesPage'
import { fakeToken } from '../../test/tokens'

vi.mock('react-map-gl/mapbox', () => import('../../test/mockMap'))

type Handler = (url: URL, init: RequestInit | undefined) => { status: number; body?: unknown }

const vehicle: VehicleResponse = {
  id: 'v1',
  plate: 'CJ-01-TRK',
  model: 'Volvo FH16',
  depotLat: 46.7712,
  depotLon: 23.6236,
  free: true,
}

const driver: DriverResponse = {
  id: 'd1',
  userId: 'u1',
  name: 'Andrei Pop',
  phone: '+40 700 000 011',
  licenceNo: 'CJ-C-000011',
  free: true,
}

const plannedRide: RideResponse = {
  id: 'r1',
  origin: { lat: 46.77, lon: 23.62, label: 'Depot' },
  destination: { lat: 46.78, lon: 23.64, label: 'Warehouse' },
  route: [
    { lat: 46.77, lon: 23.62 },
    { lat: 46.78, lon: 23.64 },
  ],
  distanceM: 2100,
  durationS: 300,
  status: 'PLANNED',
  vehicleId: 'v1',
  driverId: 'd1',
  createdAt: '2026-12-13T10:00:00Z',
  startedAt: null,
  completedAt: null,
}

const inProgressRide: RideResponse = {
  ...plannedRide,
  id: 'r2',
  origin: { lat: 46.75, lon: 23.58, label: 'West Yard' },
  destination: { lat: 46.8, lon: 23.68, label: 'Airport' },
  status: 'IN_PROGRESS',
  startedAt: '2026-12-13T10:15:00Z',
}

// Both test map clicks pick 46.78, 23.64, so the preview asks for a route between that point and itself.
const DIRECTIONS_PATH = '/directions/v5/mapbox/driving/23.64,46.78;23.64,46.78'
const directionsBody = {
  routes: [{ distance: 2100, duration: 300, geometry: { coordinates: [[23.64, 46.78], [23.65, 46.79]] } }],
}

let routes: Record<string, Handler>
let fetchMock: ReturnType<typeof vi.fn>

function stubFetch() {
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = new URL(String(input))
    const key = `${init?.method ?? 'GET'} ${url.pathname}`
    const handler = routes[key]
    if (!handler) {
      return new Response(JSON.stringify({ status: 404, message: 'no route' }), { status: 404 })
    }
    const { status, body } = handler(url, init)
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal('fetch', fetchMock)
}

function LocationProbe() {
  const location = useLocation()
  return <div data-testid="location">{location.pathname + location.search}</div>
}

function renderPage(initialEntry = '/rides') {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <RidesPage />
        <LocationProbe />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

function callsTo(method: string, path: string) {
  return fetchMock.mock.calls.filter(
    ([input, init]) =>
      (init?.method ?? 'GET') === method && new URL(String(input)).pathname === path,
  )
}

describe('RidesPage', () => {
  beforeEach(() => {
    saveToken(fakeToken('DISPATCHER'))
    routes = {
      [`GET ${DIRECTIONS_PATH}`]: () => ({ status: 200, body: directionsBody }),
      'GET /api/rides': () => ({ status: 200, body: [plannedRide] }),
      'GET /api/vehicles': () => ({ status: 200, body: [vehicle] }),
      'GET /api/drivers': () => ({ status: 200, body: [driver] }),
    }
    stubFetch()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('lists rides with plate, driver name and distance in km', async () => {
    renderPage()

    const row = (await screen.findByText('Depot')).closest('tr')!
    expect(within(row).getByText('Warehouse')).toBeInTheDocument()
    expect(within(row).getByText('2.1')).toBeInTheDocument()
    expect(await within(row).findByText('CJ-01-TRK')).toBeInTheDocument()
    expect(await within(row).findByText('Andrei Pop')).toBeInTheDocument()
  })

  it('filters by status', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'Planned' }))

    await waitFor(() =>
      expect(
        fetchMock.mock.calls.some(([input]) => String(input).endsWith('/api/rides?status=PLANNED')),
      ).toBe(true),
    )
  })

  it('creates a ride from two points picked on the map', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/rides'] = () => ({ status: 201, body: plannedRide })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    await user.click(maps[1])
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await user.click(await screen.findByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('POST', '/api/rides')).toHaveLength(1))
    const [, init] = callsTo('POST', '/api/rides')[0]
    expect(JSON.parse(String(init?.body))).toEqual({
      origin: { lat: 46.78, lon: 23.64, label: '46.7800, 23.6400' },
      destination: { lat: 46.78, lon: 23.64, label: '46.7800, 23.6400' },
    })
  })

  it('keeps Next disabled until both places are set', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const nextButton = screen.getByRole('button', { name: 'Next' })
    expect(nextButton).toBeDisabled()

    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    expect(nextButton).toBeDisabled()

    await user.click(maps[1])
    expect(nextButton).toBeEnabled()
  })

  it('previews the route with distance and time before saving', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    await user.click(maps[1])
    await user.click(screen.getByRole('button', { name: 'Next' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByText('2.1 km · about 5 min')).toBeInTheDocument()
    expect(within(dialog).getByRole('button', { name: 'Save' })).toBeEnabled()
    expect(callsTo('POST', '/api/rides')).toHaveLength(0)
  })

  it('goes back from the preview with both places kept', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    await user.click(maps[1])
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await user.click(await screen.findByRole('button', { name: 'Back' }))

    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getAllByText('46.7800, 23.6400')).toHaveLength(2)
    expect(within(dialog).getByRole('button', { name: 'Next' })).toBeEnabled()
  })

  it('blocks Save when no route is found for the preview', async () => {
    const user = userEvent.setup({ delay: null })
    routes[`GET ${DIRECTIONS_PATH}`] = () => ({ status: 200, body: { routes: [] } })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    await user.click(maps[1])
    await user.click(screen.getByRole('button', { name: 'Next' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('No route could be found between these points.')
    expect(within(dialog).getByRole('button', { name: 'Save' })).toBeDisabled()
  })

  it('shows the server message when no route is found', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/rides'] = () => ({
      status: 409,
      body: { status: 409, message: 'No route could be found between these points.' },
    })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    await user.click(maps[1])
    await user.click(screen.getByRole('button', { name: 'Next' }))
    await user.click(await screen.findByRole('button', { name: 'Save' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByText('No route could be found between these points.')).toBeInTheDocument()
  })

  it('assigns a truck and a driver', async () => {
    const user = userEvent.setup({ delay: null })
    routes['GET /api/rides'] = () => ({
      status: 200,
      body: [{ ...plannedRide, vehicleId: null, driverId: null }],
    })
    routes['PUT /api/rides/r1/assignment'] = () => ({ status: 200, body: plannedRide })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'Assign' }))
    const dialog = screen.getByRole('dialog')
    await user.click(within(dialog).getByLabelText(/Truck/))
    await user.click(await screen.findByRole('option', { name: /CJ-01-TRK/ }))
    await user.click(within(dialog).getByLabelText(/Driver/))
    await user.click(await screen.findByRole('option', { name: /Andrei Pop/ }))
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('PUT', '/api/rides/r1/assignment')).toHaveLength(1))
    const [, init] = callsTo('PUT', '/api/rides/r1/assignment')[0]
    expect(JSON.parse(String(init?.body))).toEqual({ vehicleId: 'v1', driverId: 'd1' })
  })

  it('opens a completed ride with its route and driven path', async () => {
    const user = userEvent.setup({ delay: null })
    const completedRide: RideResponse = {
      ...plannedRide,
      id: 'r3',
      origin: { lat: 45.79, lon: 24.15, label: 'Sibiu' },
      destination: { lat: 46.07, lon: 23.58, label: 'Alba Iulia' },
      status: 'COMPLETED',
      startedAt: '2026-12-13T10:15:00Z',
      completedAt: '2026-12-13T11:00:00Z',
    }
    routes['GET /api/rides'] = () => ({ status: 200, body: [completedRide] })
    routes['GET /api/tracking/rides/r3/track'] = () => ({ status: 200, body: { rideId: 'r3', points: [] } })
    renderPage()

    const row = (await screen.findByText('Sibiu')).closest('tr')!
    expect(within(row).queryByRole('button', { name: 'Edit' })).not.toBeInTheDocument()
    await user.click(within(row).getByRole('button', { name: 'View' }))

    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByText('Sibiu → Alba Iulia')).toBeInTheDocument()
    expect(await within(dialog).findByText(/CJ-01-TRK · Andrei Pop/)).toBeInTheDocument()
    await waitFor(() => expect(callsTo('GET', '/api/tracking/rides/r3/track')).toHaveLength(1))
    expect(await within(dialog).findByText('No GPS points were recorded for this ride.')).toBeInTheDocument()

    await user.click(within(dialog).getByRole('button', { name: 'Close' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    await user.click(screen.getByText('Alba Iulia'))
    expect(screen.getByRole('dialog')).toHaveTextContent('Sibiu → Alba Iulia')
  })

  it('opens the ride named by the view parameter and removes it on close', async () => {
    const user = userEvent.setup({ delay: null })
    const completedRide: RideResponse = {
      ...plannedRide,
      id: 'r3',
      origin: { lat: 45.79, lon: 24.15, label: 'Sibiu' },
      destination: { lat: 46.07, lon: 23.58, label: 'Alba Iulia' },
      status: 'COMPLETED',
      startedAt: '2026-12-13T10:15:00Z',
      completedAt: '2026-12-13T11:00:00Z',
    }
    routes['GET /api/rides'] = () => ({ status: 200, body: [plannedRide, completedRide] })
    routes['GET /api/tracking/rides/r3/track'] = () => ({ status: 200, body: { rideId: 'r3', points: [] } })
    renderPage('/rides?view=r3')

    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByText('Sibiu → Alba Iulia')).toBeInTheDocument()

    await user.click(within(dialog).getByRole('button', { name: 'Close' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(screen.getByTestId('location')).toHaveTextContent(/^\/rides$/)
  })

  it('ignores a view parameter for a ride that is not in the list', async () => {
    renderPage('/rides?view=unknown')

    await screen.findByText('Depot')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('offers no Edit, Assign or Delete on a ride in progress', async () => {
    routes['GET /api/rides'] = () => ({ status: 200, body: [inProgressRide] })
    renderPage()

    const row = (await screen.findByText('West Yard')).closest('tr')!
    expect(within(row).queryByRole('button', { name: 'Edit' })).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: 'Assign' })).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: 'Delete' })).not.toBeInTheDocument()
  })
})
