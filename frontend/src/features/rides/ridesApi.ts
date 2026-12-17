import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError, api } from '../../api/http'
import type {
  AssignmentRequest,
  RideRequest,
  RideResponse,
  RideStatus,
  SuggestedVehicleResponse,
} from '../../contracts/api'

// Prefix shared by every rides query (list, detail, current, history, suggestions), so invalidating it refreshes them all.
const RIDES_KEY = ['rides'] as const

/**
 * Fetches rides, optionally filtered by status (`GET /api/rides` or `GET /api/rides?status={status}`).
 * React Query key: `['rides', status]`.
 *
 * @param status only return rides in this status; omit for all rides.
 * @returns the query result; `data` is the `RideResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useRides(status?: RideStatus) {
  return useQuery({
    queryKey: ['rides', status] as const,
    queryFn: () => api<RideResponse[]>(status ? `/api/rides?status=${status}` : '/api/rides'),
  })
}

/**
 * Fetches one ride (`GET /api/rides/{id}`). React Query key: `['rides', id]`. Disabled while `id` is
 * undefined or empty.
 *
 * @param id ride id, if known.
 * @returns the query result; `data` is the `RideResponse`. A missing ride surfaces an `ApiError` with status 404 as `error`.
 */
export function useRide(id: string | undefined) {
  return useQuery({
    queryKey: ['rides', id] as const,
    queryFn: () => api<RideResponse>(`/api/rides/${id}`),
    enabled: Boolean(id),
  })
}

/**
 * Free trucks for a ride, nearest to its origin first (`GET /api/rides/{rideId}/suggested-vehicles`).
 * React Query key: `['rides', rideId, 'suggested-vehicles']`. Disabled while `rideId` is null.
 *
 * @param rideId the ride to suggest trucks for, or null to skip the request.
 * @returns the query result; `data` is the `SuggestedVehicleResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useSuggestedVehicles(rideId: string | null) {
  return useQuery({
    queryKey: ['rides', rideId, 'suggested-vehicles'] as const,
    queryFn: () => api<SuggestedVehicleResponse[]>(`/api/rides/${rideId}/suggested-vehicles`),
    enabled: Boolean(rideId),
  })
}

/**
 * Mutation that creates a ride (`POST /api/rides`). The server computes the route from the two places.
 * On success every query under the `['rides']` prefix is invalidated.
 *
 * @returns the mutation; call `mutate(body)` with a `RideRequest` (origin and destination). A validation failure surfaces an `ApiError` (400) as `error`.
 */
export function useCreateRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: RideRequest) => api<RideResponse>('/api/rides', { method: 'POST', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

/**
 * Mutation that changes a planned ride's places (`PUT /api/rides/{id}`). On success every query under
 * the `['rides']` prefix is invalidated.
 *
 * @returns the mutation; call `mutate({ id, origin, destination })`. Failures surface an `ApiError` as `error`, for example 409 when the ride is no longer planned.
 */
export function useUpdateRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: RideRequest & {
      /** Id of the ride to change. */
      id: string
    }) =>
      api<RideResponse>(`/api/rides/${id}`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

/**
 * Mutation that deletes a ride (`DELETE /api/rides/{id}`). On success every query under the
 * `['rides']` prefix is invalidated.
 *
 * @returns the mutation; call `mutate(id)`. Failures surface an `ApiError` as `error`.
 */
export function useDeleteRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<void>(`/api/rides/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

/**
 * Mutation that assigns a truck and a driver to a ride (`PUT /api/rides/{id}/assignment`). On success
 * every query under the `['rides']` prefix is invalidated.
 *
 * @returns the mutation; call `mutate({ id, vehicleId, driverId })`. Failures surface an `ApiError` as `error`, for example 409 when the truck or driver is already busy.
 */
export function useAssignRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...body }: AssignmentRequest & {
      /** Id of the ride to assign. */
      id: string
    }) =>
      api<RideResponse>(`/api/rides/${id}/assignment`, { method: 'PUT', body }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: RIDES_KEY }),
  })
}

/**
 * Fetches the signed-in driver's current ride (`GET /api/rides/current`), polled every 5 s so a new
 * assignment appears without a reload. React Query key: `['rides', 'current']`.
 *
 * @returns the query result; `data` is the `RideResponse`, or null when the backend answers 404 (no ride assigned). Other failures surface an `ApiError` as `error`.
 */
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

/**
 * Mutation that starts the driver's planned ride (`POST /api/rides/{id}/start`). On success the
 * returned ride is written straight into the `['rides', 'current']` cache, so the UI switches to the
 * live view at once, and the `['rides']` prefix is invalidated.
 *
 * @returns the mutation; call `mutate(id)`. Failures surface an `ApiError` as `error`.
 */
export function useStartRide() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => api<RideResponse>(`/api/rides/${id}/start`, { method: 'POST' }),
    onSuccess: (ride) => {
      // Skip the 5 s polling delay: show the started ride immediately.
      queryClient.setQueryData(['rides', 'current'], ride)
      return queryClient.invalidateQueries({ queryKey: RIDES_KEY })
    },
  })
}

/**
 * Fetches the caller's completed rides, newest first (`GET /api/rides/history`). React Query key:
 * `['rides', 'history']`.
 *
 * @returns the query result; `data` is the `RideResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useRideHistory() {
  return useQuery({
    queryKey: ['rides', 'history'] as const,
    queryFn: () => api<RideResponse[]>('/api/rides/history'),
  })
}
