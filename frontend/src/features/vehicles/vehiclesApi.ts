import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { VehicleRequest, VehicleResponse } from '../../contracts/api'

/** React Query key of the vehicle list; every vehicle mutation invalidates it. */
const VEHICLES_KEY = ['vehicles'] as const

/**
 * Fetches all vehicles with `GET /api/vehicles` (React Query key `['vehicles']`).
 *
 * @returns The query result; `data` is the list of {@link VehicleResponse}. A failed request carries an ApiError.
 */
export function useVehicles() {
  return useQuery({
    queryKey: VEHICLES_KEY,
    queryFn: () => api<VehicleResponse[]>('/api/vehicles'),
  })
}

/**
 * Mutation that creates a vehicle with `POST /api/vehicles`.
 *
 * @returns A mutation taking a {@link VehicleRequest}; resolves with the new {@link VehicleResponse}.
 *   Rejects with ApiError, for example 409 for a duplicate plate. On success it invalidates the
 *   `['vehicles']` query.
 */
export function useCreateVehicle() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: VehicleRequest) =>
      api<VehicleResponse>('/api/vehicles', { method: 'POST', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: VEHICLES_KEY }),
  })
}

/**
 * Mutation that updates a vehicle with `PUT /api/vehicles/{id}`.
 *
 * @returns A mutation taking the vehicle `id` plus a {@link VehicleRequest}; resolves with the
 *   updated {@link VehicleResponse}. Rejects with ApiError. On success it invalidates the
 *   `['vehicles']` query.
 */
export function useUpdateVehicle() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: VehicleRequest & {
      /** Id of the record to update. */
      id: string
    }) =>
      api<VehicleResponse>(`/api/vehicles/${id}`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: VEHICLES_KEY }),
  })
}

/**
 * Mutation that deletes a vehicle with `DELETE /api/vehicles/{id}`.
 *
 * @returns A mutation taking the vehicle id. Rejects with ApiError, for example when the vehicle
 *   has an unfinished ride. On success it invalidates the `['vehicles']` query.
 */
export function useDeleteVehicle() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/api/vehicles/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: VEHICLES_KEY }),
  })
}
