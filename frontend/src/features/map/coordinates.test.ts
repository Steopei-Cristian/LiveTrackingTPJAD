import { describe, expect, it } from 'vitest'
import { metresAlongRoute, routeBounds, toMapCoordinate, trackCoordinates } from './coordinates'
import { trucksFromPositions } from './fleetMapModels'

describe('map coordinates', () => {
  it('converts named latitude/longitude into Mapbox longitude/latitude pairs', () => {
    expect(toMapCoordinate({ lat: 46.77, lon: 23.62 })).toEqual([23.62, 46.77])
    expect(trackCoordinates([{ lat: 46.77, lon: 23.62, recordedAt: 'now' }])).toEqual([[23.62, 46.77]])
  })

  it('calculates bounds for a route and handles no points', () => {
    expect(routeBounds([{ lat: 46.8, lon: 23.7 }, { lat: 46.7, lon: 23.5 }])).toEqual([[23.5, 46.7], [23.7, 46.8]])
    expect(routeBounds([])).toBeNull()
  })

  it('uses a latest position and greys out missing or stale trucks', () => {
    const vehicles = [
      { id: 'v1', plate: 'CJ-1', model: 'Truck', depotLat: 46, depotLon: 23, free: true },
      { id: 'v2', plate: 'CJ-2', model: 'Truck', depotLat: 47, depotLon: 24, free: false },
    ]
    const trucks = trucksFromPositions(vehicles, new Map([
      ['v1', { vehicleId: 'v1', rideId: null, lat: 45, lon: 22, heading: 180, speedKmh: 0, recordedAt: 'now', receivedAt: 1, stale: true }],
    ]))
    expect(trucks[0]).toMatchObject({ position: { lat: 45, lon: 22 }, stale: true })
    expect(trucks[0]).not.toHaveProperty('heading')
    expect(trucks[1]).toMatchObject({ position: { lat: 47, lon: 24 }, stale: true })
  })
})

describe('metresAlongRoute', () => {
  const route = [
    { lat: 46.77, lon: 23.6 },
    { lat: 46.78, lon: 23.6 },
    { lat: 46.79, lon: 23.6 },
  ]

  it('is zero at the start and the full length at the end', () => {
    expect(metresAlongRoute(route, route[0])).toBe(0)
    expect(metresAlongRoute(route, route[2])).toBeCloseTo(2224, -1)
  })

  it('uses the nearest route point', () => {
    expect(metresAlongRoute(route, { lat: 46.7801, lon: 23.6001 })).toBeCloseTo(1112, -1)
  })
})
