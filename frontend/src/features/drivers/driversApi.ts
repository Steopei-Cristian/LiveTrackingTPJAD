import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { DriverCreateRequest, DriverResponse, DriverUpdateRequest } from '../../contracts/api'

/** React Query key of the driver list; every driver mutation invalidates it. */
const DRIVERS_KEY = ['drivers'] as const

/**
 * Fetches all drivers with `GET /api/drivers` (React Query key `['drivers']`).
 *
 * @returns The query result; `data` is the list of {@link DriverResponse}. A failed request carries an ApiError.
 */
export function useDrivers() {
  return useQuery({
    queryKey: DRIVERS_KEY,
    queryFn: () => api<DriverResponse[]>('/api/drivers'),
  })
}

/**
 * Mutation that creates a driver and its login with `POST /api/drivers`.
 *
 * @returns A mutation taking a {@link DriverCreateRequest}; resolves with the new {@link DriverResponse}.
 *   Rejects with ApiError, for example 409 when the email is already used. On success it invalidates
 *   the `['drivers']` query.
 */
export function useCreateDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: DriverCreateRequest) =>
      api<DriverResponse>('/api/drivers', { method: 'POST', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}

/**
 * Mutation that updates a driver's name, phone and licence with `PUT /api/drivers/{id}`.
 *
 * @returns A mutation taking the driver `id` plus a {@link DriverUpdateRequest}; resolves with the
 *   updated {@link DriverResponse}. Rejects with ApiError. On success it invalidates the `['drivers']` query.
 */
export function useUpdateDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: DriverUpdateRequest & {
      /** Id of the record to update. */
      id: string
    }) =>
      api<DriverResponse>(`/api/drivers/${id}`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}

/**
 * Mutation that deletes a driver, and their login, with `DELETE /api/drivers/{id}`.
 *
 * @returns A mutation taking the driver id. Rejects with ApiError, for example when the driver has
 *   an unfinished ride. On success it invalidates the `['drivers']` query.
 */
export function useDeleteDriver() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/api/drivers/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: DRIVERS_KEY }),
  })
}
