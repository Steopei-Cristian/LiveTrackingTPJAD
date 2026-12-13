import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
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

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <RidesPage />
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
    await user.click(screen.getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('POST', '/api/rides')).toHaveLength(1))
    const [, init] = callsTo('POST', '/api/rides')[0]
    expect(JSON.parse(String(init?.body))).toEqual({
      origin: { lat: 46.78, lon: 23.64, label: '46.7800, 23.6400' },
      destination: { lat: 46.78, lon: 23.64, label: '46.7800, 23.6400' },
    })
  })

  it('keeps Save disabled until both places are set', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Depot')

    await user.click(screen.getByRole('button', { name: 'New ride' }))
    const saveButton = screen.getByRole('button', { name: 'Save' })
    expect(saveButton).toBeDisabled()

    const maps = screen.getAllByTestId('map')
    await user.click(maps[0])
    expect(saveButton).toBeDisabled()

    await user.click(maps[1])
    expect(saveButton).toBeEnabled()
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
    await user.click(screen.getByRole('button', { name: 'Save' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      'No route could be found between these points.',
    )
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

  it('offers no Edit, Assign or Delete on a ride in progress', async () => {
    routes['GET /api/rides'] = () => ({ status: 200, body: [inProgressRide] })
    renderPage()

    const row = (await screen.findByText('West Yard')).closest('tr')!
    expect(within(row).queryByRole('button', { name: 'Edit' })).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: 'Assign' })).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: 'Delete' })).not.toBeInTheDocument()
  })
})
