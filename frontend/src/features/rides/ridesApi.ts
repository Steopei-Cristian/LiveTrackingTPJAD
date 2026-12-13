import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError, api } from '../../api/http'
import type {
  AssignmentRequest,
  RideRequest,
  RideResponse,
  RideStatus,
  SuggestedVehicleResponse,
} from '../../contracts/api'

const RIDES_KEY = ['rides'] as const

export function useRides(status?: RideStatus) {
  return useQuery({
    queryKey: ['rides', status] as const,
    queryFn: () => api<RideResponse[]>(status ? `/api/rides?status=${status}` : '/api/rides'),
  })
}

export function useRide(id: string | undefined) {
  return useQuery({
    queryKey: ['rides', id] as const,
    queryFn: () => api<RideResponse>(`/api/rides/${id}`),
    enabled: Boolean(id),
  })
}

/** Free trucks for a ride, nearest to its origin first. */
export function useSuggestedVehicles(rideId: string | null) {
  return useQuery({
    queryKey: ['rides', rideId, 'suggested-vehicles'] as const,
    queryFn: () => api<SuggestedVehicleResponse[]>(`/api/rides/${rideId}/suggested-vehicles`),
    enabled: Boolean(rideId),
  })
}

export function useCreateRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: RideRequest) => api<RideResponse>('/api/rides', { method: 'POST', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

export function useUpdateRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: RideRequest & { id: string }) =>
      api<RideResponse>(`/api/rides/${id}`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

export function useDeleteRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/api/rides/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

export function useAssignRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: AssignmentRequest & { id: string }) =>
      api<RideResponse>(`/api/rides/${id}/assignment`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

export function useCurrentRide() {
  return useQuery({
    queryKey: ['rides', 'current'] as const,
    refetchInterval: 5000,
    queryFn: async (): Promise<RideResponse | null> => {
      try {
        return await api<RideResponse>('/api/rides/current')
      } catch (err) {
        if (err instanceof ApiError && err.status === 404) return null
        throw err
      }
    },
  })
}

export function useStartRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<RideResponse>(`/api/rides/${id}/start`, { method: 'POST' }),
    onSuccess: (ride) => {
      queryClient.setQueryData(['rides', 'current'], ride)
      return queryClient.invalidateQueries({ queryKey: RIDES_KEY })
    },
  })
}

export function useRideHistory() {
  return useQuery({
    queryKey: ['rides', 'history'] as const,
    queryFn: () => api<RideResponse[]>('/api/rides/history'),
  })
}
