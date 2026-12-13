import { useQuery } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { RideResponse, RideTrackResponse } from '../../contracts/api'

/** Track-B adapter until A3's shared ridesApi hook is merged. */
export function useRideHistory() {
  return useQuery({
    queryKey: ['rides', 'history'],
    queryFn: () => api<RideResponse[]>('/api/rides/history'),
  })
}

export function useRideTrack(rideId: string | null) {
  return useQuery({
    queryKey: ['tracking', 'rides', rideId, 'track'],
    queryFn: () => api<RideTrackResponse>(`/api/tracking/rides/${rideId}/track`),
    enabled: rideId !== null,
  })
}
