import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import { fakeToken } from '../test/tokens'
import { HistoryPage } from './HistoryPage'

const ride = {
  id: 'r1', origin: { lat: 46.7, lon: 23.6, label: 'Depot' }, destination: { lat: 46.8, lon: 23.7, label: 'Client' },
  route: [{ lat: 46.7, lon: 23.6 }, { lat: 46.8, lon: 23.7 }], distanceM: 2100, durationS: 500,
  status: 'COMPLETED', vehicleId: 'v1', driverId: 'd1', createdAt: '2026-12-13T10:00:00Z', startedAt: '2026-12-13T10:01:00Z', completedAt: '2026-12-13T10:10:00Z',
}

beforeEach(() => {
  saveToken(fakeToken('DRIVER'))
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => {
    const url = String(input)
    if (url.endsWith('/api/rides/history')) return Response.json([ride])
    if (url.endsWith('/api/tracking/rides/r1/track')) return Response.json({ rideId: 'r1', points: [{ lat: 46.71, lon: 23.61, recordedAt: '2026-12-13T10:02:00Z' }, { lat: 46.79, lon: 23.69, recordedAt: '2026-12-13T10:08:00Z' }] })
    return new Response('', { status: 404 })
  }))
})

describe('HistoryPage', () => {
  it('loads completed rides and fetches the chronological path when selected', async () => {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    render(<QueryClientProvider client={client}><HistoryPage /></QueryClientProvider>)
    fireEvent.click(await screen.findByRole('button', { name: /Depot → Client/ }))

    expect(await screen.findByRole('heading', { name: 'Depot → Client' })).toBeInTheDocument()
    expect(vi.mocked(fetch)).toHaveBeenCalledWith(expect.stringContaining('/api/tracking/rides/r1/track'), expect.anything())
  })

  it('shows an empty state when there are no completed rides', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => Response.json([])))
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    render(<QueryClientProvider client={client}><HistoryPage /></QueryClientProvider>)
    expect(await screen.findByText('No completed rides yet.')).toBeInTheDocument()
  })
})
