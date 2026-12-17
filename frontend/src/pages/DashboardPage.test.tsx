import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import dayjs from 'dayjs'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import type { StatsResponse } from '../contracts/api'
import { fakeToken } from '../test/tokens'
import { DashboardPage } from './DashboardPage'

const stats: StatsResponse = {
  from: '2026-12-10',
  to: '2026-12-16',
  rides: { completed: 12, inProgress: 1, planned: 2 },
  distance: { totalKm: 412.6, averageKmPerRide: 34.4 },
  distanceMeasured: true,
  perDay: [
    { date: '2026-12-10', completedRides: 0, km: 0 },
    { date: '2026-12-11', completedRides: 3, km: 90.2 },
  ],
  perTruck: [{ vehicleId: 'v1', plate: 'CJ-01-TRK', rides: 5, km: 217 }],
  perDriver: [{ driverId: 'd1', name: 'Andrei Pop', rides: 7, km: 260.3 }],
}

const drivers = [
  { id: 'd1', userId: 'u1', name: 'Andrei Pop', phone: '', licenceNo: 'CJ1', free: true },
  { id: 'd2', userId: 'u2', name: 'Maria Ionescu', phone: '', licenceNo: 'CJ2', free: true },
]

let respond: (url: URL) => StatsResponse

function statsRequests(): URL[] {
  return vi.mocked(fetch).mock.calls.map(([input]) => new URL(String(input))).filter((url) => url.pathname === '/api/stats')
}

function lastStatsRequest(): URL {
  return statsRequests().at(-1)!
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={client}>
      <DashboardPage />
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  saveToken(fakeToken('DISPATCHER'))
  respond = () => stats
  vi.stubGlobal(
    'fetch',
    vi.fn(async (input: RequestInfo | URL) => {
      const url = new URL(String(input))
      return Response.json(url.pathname === '/api/drivers' ? drivers : respond(url))
    }),
  )
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('DashboardPage', () => {
  it('starts with the last 7 days', async () => {
    renderPage()

    expect(await screen.findByText('412.6')).toBeInTheDocument()
    const request = lastStatsRequest()
    expect(request.searchParams.get('from')).toBe(dayjs().subtract(6, 'day').format('YYYY-MM-DD'))
    expect(request.searchParams.get('to')).toBe(dayjs().format('YYYY-MM-DD'))
    expect(request.searchParams.has('driverId')).toBe(false)
  })

  it('all time asks with no dates', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('412.6')

    await user.click(screen.getByRole('button', { name: 'All time' }))

    await vi.waitFor(() => expect(lastStatsRequest().search).toBe(''))
  })

  it('last 30 days asks for today and the 29 days before it', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('412.6')

    await user.click(screen.getByRole('button', { name: 'Last 30 days' }))

    await vi.waitFor(() =>
      expect(lastStatsRequest().searchParams.get('from')).toBe(dayjs().subtract(29, 'day').format('YYYY-MM-DD')),
    )
  })

  it('shows totals and the per-truck list', async () => {
    renderPage()

    expect(await screen.findByText('412.6')).toBeInTheDocument()
    expect(screen.getByText('Completed rides')).toBeInTheDocument()
    expect(screen.getByText('In progress (now)')).toBeInTheDocument()
    expect(within(screen.getByRole('cell', { name: 'CJ-01-TRK' }).closest('tr')!).getByText('217.0')).toBeInTheDocument()
  })

  it('filters to a clicked driver and the driver menu switches or clears the filter', async () => {
    const user = userEvent.setup()
    renderPage()

    await user.click(await screen.findByRole('cell', { name: 'Andrei Pop' }))

    await vi.waitFor(() => expect(lastStatsRequest().searchParams.get('driverId')).toBe('d1'))
    expect(screen.getByRole('combobox', { name: 'Driver' })).toHaveTextContent('Andrei Pop')
    expect(screen.queryByRole('columnheader', { name: 'Plate' })).not.toBeInTheDocument()

    await user.click(screen.getByRole('combobox', { name: 'Driver' }))
    await user.click(await screen.findByRole('option', { name: 'Maria Ionescu' }))
    await vi.waitFor(() => expect(lastStatsRequest().searchParams.get('driverId')).toBe('d2'))

    await user.click(screen.getByRole('combobox', { name: 'Driver' }))
    await user.click(await screen.findByRole('option', { name: 'All drivers' }))

    await vi.waitFor(() => expect(lastStatsRequest().searchParams.has('driverId')).toBe(false))
    expect(await screen.findByRole('cell', { name: 'Andrei Pop' })).toBeInTheDocument()
  })

  it('explains when distances are planned ones', async () => {
    respond = () => ({ ...stats, distanceMeasured: false })
    renderPage()

    expect(
      await screen.findByText('Distances are planned distances; the driven paths could not be loaded.'),
    ).toBeInTheDocument()
  })

  it('shows the server message when loading fails', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => Response.json({ status: 400, message: 'The start date must be on or before the end date.' }, { status: 400 })),
    )
    renderPage()

    expect(await screen.findByText('The start date must be on or before the end date.')).toBeInTheDocument()
  })

  it('shows zeros, not an error, for a period without rides', async () => {
    respond = () => ({
      ...stats,
      rides: { completed: 0, inProgress: 0, planned: 0 },
      distance: { totalKm: 0, averageKmPerRide: 0 },
      perDay: [{ date: '2026-12-16', completedRides: 0, km: 0 }],
      perTruck: [],
      perDriver: [],
    })
    renderPage()

    expect(await screen.findAllByText('0.0')).toHaveLength(2)
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})
