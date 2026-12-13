import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { DriverCreateRequest, DriverResponse, DriverUpdateRequest } from '../../contracts/api'

const DRIVERS_KEY = ['drivers'] as const

export function useDrivers() {
  return useQuery({
    queryKey: DRIVERS_KEY,
    queryFn: () => api<DriverResponse[]>('/api/drivers'),
  })
}

export function useCreateDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: DriverCreateRequest) =>
      api<DriverResponse>('/api/drivers', { method: 'POST', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}

export function useUpdateDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: DriverUpdateRequest & { id: string }) =>
      api<DriverResponse>(`/api/drivers/${id}`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}

export function useDeleteDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/api/drivers/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}
