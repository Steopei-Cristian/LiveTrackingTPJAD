import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type {
  DriverResponse,
  RideResponse,
  SuggestedVehicleResponse,
  VehicleResponse,
} from '../../contracts/api'
import { AssignDialog } from './AssignDialog'

const vehicles: VehicleResponse[] = [
  { id: 'v1', plate: 'CJ-01-TRK', model: 'Volvo FH16', depotLat: 46.77, depotLon: 23.62, free: true },
  { id: 'v2', plate: 'CJ-02-TRK', model: 'Scania R450', depotLat: 46.75, depotLon: 23.58, free: true },
  { id: 'v3', plate: 'CJ-03-TRK', model: 'MAN TGX', depotLat: 46.8, depotLon: 23.68, free: true },
  { id: 'v4', plate: 'CJ-04-TRK', model: 'DAF XF', depotLat: 46.79, depotLon: 23.6, free: true },
]

const drivers: DriverResponse[] = [
  { id: 'd1', userId: 'u1', name: 'Andrei Pop', phone: '+40 700 000 011', licenceNo: 'CJ-C-000011', free: true },
]

const ride: RideResponse = {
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
  vehicleId: null,
  driverId: null,
  createdAt: '2026-12-13T10:00:00Z',
  startedAt: null,
  completedAt: null,
}

const suggestions: SuggestedVehicleResponse[] = [
  { vehicleId: 'v2', plate: 'CJ-02-TRK', model: 'Scania R450', distanceM: 1200 },
  { vehicleId: 'v1', plate: 'CJ-01-TRK', model: 'Volvo FH16', distanceM: 3450 },
  { vehicleId: 'v3', plate: 'CJ-03-TRK', model: 'MAN TGX', distanceM: null },
  { vehicleId: 'v4', plate: 'CJ-04-TRK', model: 'DAF XF', distanceM: null },
]

let suggestionResponse: { status: number; body: unknown }

function stubFetch() {
  vi.stubGlobal(
    'fetch',
    vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      const url = new URL(String(input))
      if ((init?.method ?? 'GET') === 'GET' && url.pathname === '/api/rides/r1/suggested-vehicles') {
        return new Response(JSON.stringify(suggestionResponse.body), { status: suggestionResponse.status })
      }
      return new Response(JSON.stringify({ status: 404, message: 'no route' }), { status: 404 })
    }),
  )
}

function renderDialog() {
  const onAssign = vi.fn()
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <AssignDialog
        open
        ride={ride}
        vehicles={vehicles}
        drivers={drivers}
        saving={false}
        error={null}
        onAssign={onAssign}
        onClose={() => {}}
      />
    </QueryClientProvider>,
  )
  return { onAssign }
}

describe('AssignDialog', () => {
  beforeEach(() => {
    suggestionResponse = { status: 200, body: suggestions }
    stubFetch()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('lists suggested trucks nearest first with their distance', async () => {
    renderDialog()

    expect(screen.getByText('Finding nearby trucks…')).toBeInTheDocument()
    const list = await screen.findByRole('list', { name: 'Suggested trucks' })
    const items = within(list).getAllByRole('button')
    expect(items).toHaveLength(3)
    expect(items[0]).toHaveTextContent('CJ-02-TRK')
    expect(items[0]).toHaveTextContent('1.2 km')
    expect(items[1]).toHaveTextContent('CJ-01-TRK')
    expect(items[1]).toHaveTextContent('3.5 km')
    expect(items[2]).toHaveTextContent('CJ-03-TRK')
    expect(within(list).queryByText('CJ-04-TRK')).not.toBeInTheDocument()
  })

  it('selects a suggested truck in the Truck field', async () => {
    const user = userEvent.setup({ delay: null })
    const { onAssign } = renderDialog()
    const dialog = screen.getByRole('dialog')

    await user.click(await screen.findByRole('button', { name: /CJ-02-TRK/ }))
    expect(within(dialog).getByRole('combobox', { name: /Truck/ })).toHaveTextContent('CJ-02-TRK')

    await user.click(within(dialog).getByLabelText(/Driver/))
    await user.click(await screen.findByRole('option', { name: /Andrei Pop/ }))
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))

    expect(onAssign).toHaveBeenCalledWith({ vehicleId: 'v2', driverId: 'd1' })
  })

  it('shows Position unknown for a truck without a distance', async () => {
    renderDialog()

    const item = await screen.findByRole('button', { name: /CJ-03-TRK/ })
    expect(item).toHaveTextContent('Position unknown')
  })

  it('says so when no truck is free', async () => {
    suggestionResponse = { status: 200, body: [] }
    renderDialog()

    expect(await screen.findByText('No free trucks.')).toBeInTheDocument()
  })

  it('still allows assigning when suggestions fail', async () => {
    suggestionResponse = {
      status: 502,
      body: { status: 502, message: 'The tracking service could not be reached.' },
    }
    const user = userEvent.setup({ delay: null })
    const { onAssign } = renderDialog()
    const dialog = screen.getByRole('dialog')

    expect(await screen.findByText('Suggestions are unavailable. You can still pick a truck.')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveClass('MuiAlert-colorInfo')

    await user.click(within(dialog).getByLabelText(/Truck/))
    await user.click(await screen.findByRole('option', { name: /CJ-01-TRK/ }))
    await user.click(within(dialog).getByLabelText(/Driver/))
    await user.click(await screen.findByRole('option', { name: /Andrei Pop/ }))
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(onAssign).toHaveBeenCalledWith({ vehicleId: 'v1', driverId: 'd1' }))
  })
})
