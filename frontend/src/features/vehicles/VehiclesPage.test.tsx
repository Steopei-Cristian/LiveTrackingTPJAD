import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { VehicleResponse } from '../../contracts/api'
import { VehiclesPage } from '../../pages/VehiclesPage'
import { fakeToken } from '../../test/tokens'

vi.mock('react-map-gl/mapbox', () => import('../../test/mockMap'))

type Handler = (init: RequestInit | undefined) => { status: number; body?: unknown }

const volvo: VehicleResponse = {
  id: 'v1',
  plate: 'CJ-01-TRK',
  model: 'Volvo FH16',
  depotLat: 46.7712,
  depotLon: 23.6236,
  free: true,
}

let routes: Record<string, Handler>
let fetchMock: ReturnType<typeof vi.fn>

function stubFetch() {
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = new URL(String(input))
    const key = `${init?.method ?? 'GET'} ${url.pathname}`
    const handler = routes[key]
    if (!handler) return new Response(JSON.stringify({ status: 404, message: 'no route' }), { status: 404 })
    const { status, body } = handler(init)
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal('fetch', fetchMock)
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <VehiclesPage />
    </QueryClientProvider>,
  )
}

function callsTo(method: string, path: string) {
  return fetchMock.mock.calls.filter(
    ([input, init]) => (init?.method ?? 'GET') === method && new URL(String(input)).pathname === path,
  )
}

describe('VehiclesPage', () => {
  beforeEach(() => {
    saveToken(fakeToken('DISPATCHER'))
    routes = { 'GET /api/vehicles': () => ({ status: 200, body: [volvo] }) }
    stubFetch()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('lists vehicles with their status', async () => {
    renderPage()

    const row = (await screen.findByText('CJ-01-TRK')).closest('tr')!
    expect(within(row).getByText('Volvo FH16')).toBeInTheDocument()
    expect(within(row).getByText('Free')).toBeInTheDocument()
  })

  it('shows the empty state', async () => {
    routes['GET /api/vehicles'] = () => ({ status: 200, body: [] })
    renderPage()

    expect(await screen.findByText('No vehicles yet.')).toBeInTheDocument()
  })

  it('creates a vehicle with a depot picked on the map', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/vehicles'] = (init) => ({
      status: 201,
      body: { ...JSON.parse(String(init?.body)), id: 'v2', free: true },
    })
    renderPage()
    await screen.findByText('CJ-01-TRK')

    await user.click(screen.getByRole('button', { name: 'Add vehicle' }))
    await user.type(screen.getByLabelText(/Plate/), 'CJ-09-TRK')
    await user.type(screen.getByLabelText(/Model/), 'MAN TGX')
    await user.click(screen.getByTestId('map'))
    await user.click(screen.getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('POST', '/api/vehicles')).toHaveLength(1))
    const [, init] = callsTo('POST', '/api/vehicles')[0]
    expect(JSON.parse(String(init?.body))).toEqual({
      plate: 'CJ-09-TRK',
      model: 'MAN TGX',
      depotLat: 46.78,
      depotLon: 23.64,
    })
  })

  it('keeps Save disabled until a depot is picked', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('CJ-01-TRK')

    await user.click(screen.getByRole('button', { name: 'Add vehicle' }))
    await user.type(screen.getByLabelText(/Plate/), 'CJ-09-TRK')
    await user.type(screen.getByLabelText(/Model/), 'MAN TGX')
    expect(screen.getByRole('button', { name: 'Save' })).toBeDisabled()

    await user.click(screen.getByTestId('map'))
    expect(screen.getByRole('button', { name: 'Save' })).toBeEnabled()
  })

  it('shows the server message when the plate is taken', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/vehicles'] = () => ({
      status: 409,
      body: { status: 409, message: 'A vehicle with plate CJ-01-TRK already exists.' },
    })
    renderPage()
    await screen.findByText('CJ-01-TRK')

    await user.click(screen.getByRole('button', { name: 'Add vehicle' }))
    await user.type(screen.getByLabelText(/Plate/), 'cj-01-trk')
    await user.type(screen.getByLabelText(/Model/), 'DAF XF')
    await user.click(screen.getByTestId('map'))
    await user.click(screen.getByRole('button', { name: 'Save' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      'A vehicle with plate CJ-01-TRK already exists.',
    )
  })

  it('deletes a vehicle after confirmation', async () => {
    const user = userEvent.setup({ delay: null })
    routes['DELETE /api/vehicles/v1'] = () => ({ status: 204 })
    renderPage()
    await screen.findByText('CJ-01-TRK')

    await user.click(screen.getByRole('button', { name: 'Delete' }))
    expect(callsTo('DELETE', '/api/vehicles/v1')).toHaveLength(0)

    const dialog = screen.getByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: 'Delete' }))

    await waitFor(() => expect(callsTo('DELETE', '/api/vehicles/v1')).toHaveLength(1))
  })
})
