import { useQuery } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { RideResponse, RideTrackResponse } from '../../contracts/api'

/**
 * Fetches the caller's completed rides, newest first (`GET /api/rides/history`). A driver receives
 * only their own rides, a dispatcher all of them. Track-B adapter until A3's shared ridesApi hook is
 * merged. React Query key: `['rides', 'history']`.
 *
 * @returns the query result; `data` is the `RideResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useRideHistory() {
  return useQuery({
    queryKey: ['rides', 'history'],
    queryFn: () => api<RideResponse[]>('/api/rides/history'),
  })
}

/**
 * Fetches the recorded GPS path of one ride (`GET /api/tracking/rides/{rideId}/track`).
 * React Query key: `['tracking', 'rides', rideId, 'track']`. The query is disabled while `rideId` is null.
 *
 * @param rideId id of the ride, or null to skip the request.
 * @returns the query result; `data` is the `RideTrackResponse` with its ordered `points`. A failed request surfaces an `ApiError` (for example 403/404) as `error`.
 */
export function useRideTrack(rideId: string | null) {
  return useQuery({
    queryKey: ['tracking', 'rides', rideId, 'track'],
    queryFn: () => api<RideTrackResponse>(`/api/tracking/rides/${rideId}/track`),
    enabled: rideId !== null,
  })
}
