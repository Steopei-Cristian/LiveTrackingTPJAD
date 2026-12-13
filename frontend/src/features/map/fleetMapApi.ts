import { useQuery } from '@tanstack/react-query'
import { api } from '../../api/http'
import type { DriverResponse, FleetSummaryResponse, RideResponse, VehicleResponse } from '../../contracts/api'

/** Track-B adapter over A2/A3 public endpoints; replace with shared feature hooks when they land. */
export function useMapVehicles() {
  return useQuery({ queryKey: ['vehicles'], queryFn: () => api<VehicleResponse[]>('/api/vehicles') })
}

export function useMapDrivers() {
  return useQuery({ queryKey: ['drivers'], queryFn: () => api<DriverResponse[]>('/api/drivers') })
}

export function useMapSummary() {
  return useQuery({ queryKey: ['fleet', 'summary'], queryFn: () => api<FleetSummaryResponse>('/api/fleet/summary') })
}

export function useMapRides() {
  return useQuery({ queryKey: ['rides', 'map'], queryFn: () => api<RideResponse[]>('/api/rides') })
}
