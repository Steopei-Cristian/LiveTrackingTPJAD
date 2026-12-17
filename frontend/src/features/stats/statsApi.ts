import { keepPreviousData, useQuery } from '@tanstack/react-query'
import dayjs from 'dayjs'
import { api } from '../../api/http'
import type { StatsResponse } from '../../contracts/api'
import { periodRange, type Period } from './periods'

/** Arguments of {@link useStats}. */
export interface UseStatsArgs {
  /** Reporting period; converted to the `from`/`to` query parameters. */
  period: Period
  /** Restrict a fleet query to one driver (`driverId` parameter). Ignored when `mine` is true. */
  driverId?: string | null
  /** The logged-in driver's own statistics instead of the fleet's. */
  mine?: boolean
}

/**
 * Fetches ride statistics: `GET /api/stats` for the fleet (dispatcher, optionally with `driverId`),
 * or `GET /api/stats/me` for the signed-in driver, with optional `from` and `to` day parameters.
 * React Query key: `['stats', 'me' | 'fleet', from, to, driverId ?? null]`. The previous result is kept
 * as placeholder data while a new period or driver loads (`isPlaceholderData`), so the dashboard does not blank.
 *
 * @param args the period, optional driver and `mine` switch; see {@link UseStatsArgs}.
 * @returns the query result; `data` is the `StatsResponse`. A failed request surfaces an `ApiError` as `error`.
 */
export function useStats({ period, driverId, mine = false }: UseStatsArgs) {
  const { from, to } = periodRange(period, dayjs())
  return useQuery({
    placeholderData: keepPreviousData,
    queryKey: ['stats', mine ? 'me' : 'fleet', from, to, driverId ?? null],
    queryFn: () => {
      const params = new URLSearchParams()
      if (from) params.set('from', from)
      if (to) params.set('to', to)
      if (!mine && driverId) params.set('driverId', driverId)
      const query = params.toString()
      return api<StatsResponse>(`${mine ? '/api/stats/me' : '/api/stats'}${query ? `?${query}` : ''}`)
    },
  })
}
