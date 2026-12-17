import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, useLocation } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import { fakeToken } from '../test/tokens'
import { MapPage } from './MapPage'

vi.mock('../features/live/useLiveConnection', () => ({ useLiveConnection: () => 'connected' }))

const vehicle = { id: 'v1', plate: 'CJ-01-TRK', model: 'Volvo', depotLat: 46.77, depotLon: 23.62, free: false }
const ride = {
  id: 'r1', origin: { lat: 46.7, lon: 23.6, label: 'Depot' }, destination: { lat: 46.8, lon: 23.7, label: 'Client' },
  route: [{ lat: 46.7, lon: 23.6 }, { lat: 46.8, lon: 23.7 }], distanceM: 1200, durationS: 300,
  status: 'IN_PROGRESS', vehicleId: 'v1', driverId: 'd1', createdAt: '2026-12-13T10:00:00Z', startedAt: '2026-12-13T10:01:00Z', completedAt: null,
}

function LocationProbe() {
  const location = useLocation()
  return <div data-testid="location">{location.pathname + location.search}</div>
}

function renderPage(initialEntry = '/map') {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <MapPage />
        <LocationProbe />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  saveToken(fakeToken('DISPATCHER'))
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.endsWith('/api/vehicles')) return Response.json([vehicle])
    if (url.endsWith('/api/drivers')) return Response.json([{ id: 'd1', userId: 'u1', name: 'Dana Driver', phone: '', licenceNo: '', free: false }])
    if (url.endsWith('/api/fleet/summary')) return Response.json({ vehiclesTotal: 1, vehiclesFree: 0, driversTotal: 1, driversFree: 0, ridesPlanned: 0, ridesInProgress: 1, ridesCompleted: 0 })
    if (url.endsWith('/api/rides')) return Response.json([ride])
    return new Response('', { status: 404 })
  }))
})

describe('MapPage', () => {
  it('shows fleet summary and lets the dispatcher select, inspect, and unlock a truck', async () => {
    renderPage()
    const truck = await screen.findByRole('button', { name: /CJ-01-TRK/ })
    expect(screen.getByText('Vehicles free').previousSibling).toHaveTextContent('0/1')

    fireEvent.click(truck)

    expect(await screen.findByText('Depot → Client')).toBeInTheDocument()
    expect(screen.getByText('Driver: Dana Driver')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Stop following' }))
    expect(screen.queryByRole('button', { name: 'Stop following' })).not.toBeInTheDocument()
  })

  it('selects and locks the truck named by the vehicle parameter, then removes it', async () => {
    renderPage('/map?vehicle=v1')

    expect(await screen.findByRole('button', { name: 'Stop following' })).toBeInTheDocument()
    expect(screen.getByText('Depot → Client')).toBeInTheDocument()
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/^\/map$/))
  })

  it('ignores a vehicle that is not in the list', async () => {
    renderPage('/map?vehicle=unknown')

    await screen.findByRole('button', { name: /CJ-01-TRK/ })
    expect(screen.queryByRole('button', { name: 'Stop following' })).not.toBeInTheDocument()
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/^\/map$/))
  })
})
