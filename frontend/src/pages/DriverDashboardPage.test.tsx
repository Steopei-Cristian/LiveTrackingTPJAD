import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import dayjs from 'dayjs'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import type { StatsResponse } from '../contracts/api'
import { fakeToken } from '../test/tokens'
import { DriverDashboardPage } from './DriverDashboardPage'

const stats: StatsResponse = {
  from: '2026-12-10',
  to: '2026-12-16',
  rides: { completed: 4, inProgress: 0, planned: 1 },
  distance: { totalKm: 96.4, averageKmPerRide: 24.1 },
  distanceMeasured: true,
  perDay: [{ date: '2026-12-10', completedRides: 1, km: 20 }],
  perTruck: [],
  perDriver: [],
}

beforeEach(() => {
  saveToken(fakeToken('DRIVER'))
  vi.stubGlobal('fetch', vi.fn(async () => Response.json(stats)))
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('DriverDashboardPage', () => {
  it('loads the own statistics for the last 7 days', async () => {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    render(
      <QueryClientProvider client={client}>
        <DriverDashboardPage />
      </QueryClientProvider>,
    )

    expect(await screen.findByText('96.4')).toBeInTheDocument()
    const url = new URL(String(vi.mocked(fetch).mock.calls[0][0]))
    expect(url.pathname).toBe('/api/stats/me')
    expect(url.searchParams.get('from')).toBe(dayjs().subtract(6, 'day').format('YYYY-MM-DD'))
    expect(url.searchParams.get('to')).toBe(dayjs().format('YYYY-MM-DD'))
    expect(screen.queryByText('Trucks')).not.toBeInTheDocument()
    expect(screen.queryByText('Drivers')).not.toBeInTheDocument()
  })
})
