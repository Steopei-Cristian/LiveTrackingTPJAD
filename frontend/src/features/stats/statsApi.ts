import { keepPreviousData, useQuery } from '@tanstack/react-query'
import dayjs from 'dayjs'
import { api } from '../../api/http'
import type { StatsResponse } from '../../contracts/api'
import { periodRange, type Period } from './periods'

export interface UseStatsArgs {
  period: Period
  driverId?: string | null
  /** The logged-in driver's own statistics instead of the fleet's. */
  mine?: boolean
}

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
