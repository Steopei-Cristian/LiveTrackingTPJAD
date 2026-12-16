import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import { fakeToken } from '../test/tokens'
import { DispatcherHistoryPage } from './DispatcherHistoryPage'

const base = {
  route: [{ lat: 46.7, lon: 23.6 }, { lat: 46.8, lon: 23.7 }], distanceM: 2100, durationS: 500,
  status: 'COMPLETED', createdAt: '2026-12-13T10:00:00Z', startedAt: '2026-12-13T10:01:00Z',
}
const older = { ...base, id: 'r1', origin: { lat: 46.7, lon: 23.6, label: 'Depot' }, destination: { lat: 46.8, lon: 23.7, label: 'Client' }, vehicleId: 'v1', driverId: 'd1', completedAt: '2026-12-13T10:10:00Z' }
const newer = { ...base, id: 'r2', origin: { lat: 46.7, lon: 23.6, label: 'Yard' }, destination: { lat: 46.8, lon: 23.7, label: 'Airport' }, vehicleId: 'v2', driverId: 'd2', completedAt: '2026-12-14T09:00:00Z' }

beforeEach(() => {
  saveToken(fakeToken('DISPATCHER'))
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.endsWith('/api/rides?status=COMPLETED')) return Response.json([older, newer])
    if (url.endsWith('/api/vehicles')) return Response.json([{ id: 'v1', plate: 'CJ-01-TRK' }, { id: 'v2', plate: 'CJ-02-TRK' }])
    if (url.endsWith('/api/drivers')) return Response.json([{ id: 'd1', name: 'Andrei Pop' }, { id: 'd2', name: 'Maria Ionescu' }])
    if (url.endsWith('/api/tracking/rides/r1/track')) return Response.json({ rideId: 'r1', points: [] })
    return new Response('', { status: 404 })
  }))
})

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(<QueryClientProvider client={client}><DispatcherHistoryPage /></QueryClientProvider>)
}

describe('DispatcherHistoryPage', () => {
  it('lists every completed ride newest first with its truck and driver', async () => {
    renderPage()
    const list = await screen.findByRole('list', { name: 'Completed rides' })
    expect(await within(list).findByText(/CJ-02-TRK · Maria Ionescu/)).toBeInTheDocument()
    const items = within(list).getAllByRole('button')
    expect(items[0]).toHaveTextContent('Yard → Airport')
    expect(items[1]).toHaveTextContent('Depot → Client')
    expect(items[1]).toHaveTextContent('CJ-01-TRK · Andrei Pop')
  })

  it('loads the driven path of the selected ride', async () => {
    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: /Depot → Client/ }))
    expect(await screen.findByRole('heading', { name: 'Depot → Client' })).toBeInTheDocument()
    expect(vi.mocked(fetch)).toHaveBeenCalledWith(expect.stringContaining('/api/tracking/rides/r1/track'), expect.anything())
  })
})
