import { useQuery } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { DriverResponse, FleetSummaryResponse, RideResponse, VehicleResponse } from '../../contracts/api'

/**
 * Fetches the whole vehicle list for the fleet map (`GET /api/vehicles`). Track-B adapter over the
 * A2/A3 public endpoints; replace with shared feature hooks when they land.
 * React Query key: `['vehicles']`.
 *
 * @returns the query result; `data` is the `VehicleResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useMapVehicles() {
  return useQuery({ queryKey: ['vehicles'], queryFn: () => api<VehicleResponse[]>('/api/vehicles') })
}

/**
 * Fetches all drivers for the fleet map (`GET /api/drivers`). React Query key: `['drivers']`.
 *
 * @returns the query result; `data` is the `DriverResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useMapDrivers() {
  return useQuery({ queryKey: ['drivers'], queryFn: () => api<DriverResponse[]>('/api/drivers') })
}

/**
 * Fetches the fleet totals shown on the dashboard (`GET /api/fleet/summary`). React Query key: `['fleet', 'summary']`.
 *
 * @returns the query result; `data` is the `FleetSummaryResponse`. A failed request surfaces an `ApiError` as `error`.
 */
export function useMapSummary() {
  return useQuery({ queryKey: ['fleet', 'summary'], queryFn: () => api<FleetSummaryResponse>('/api/fleet/summary') })
}

/**
 * Fetches all rides for the map side panel (`GET /api/rides`). React Query key: `['rides', 'map']`
 * (separate from the rides feature's own keys, so the two caches do not overwrite each other).
 *
 * @returns the query result; `data` is the `RideResponse[]`. A failed request surfaces an `ApiError` as `error`.
 */
export function useMapRides() {
  return useQuery({ queryKey: ['rides', 'map'], queryFn: () => api<RideResponse[]>('/api/rides') })
}
