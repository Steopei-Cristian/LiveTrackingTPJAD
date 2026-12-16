import { afterEach, describe, expect, it, vi } from 'vitest'
import { fetchRoutePreview, NO_ROUTE_MESSAGE } from './directions'

const origin = { lat: 46.77, lon: 23.62 }
const destination = { lat: 46.78, lon: 23.64 }

describe('fetchRoutePreview', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('asks for the driving route with lon,lat order and returns lat/lon points', async () => {
    const fetchMock = vi.fn(async (_input: RequestInfo | URL) =>
      new Response(JSON.stringify({
        routes: [{ distance: 2100, duration: 300, geometry: { coordinates: [[23.62, 46.77], [23.63, 46.775], [23.64, 46.78]] } }],
      })),
    )
    vi.stubGlobal('fetch', fetchMock)

    const preview = await fetchRoutePreview(origin, destination)

    const url = new URL(String(fetchMock.mock.calls[0][0]))
    expect(url.pathname).toBe('/directions/v5/mapbox/driving/23.62,46.77;23.64,46.78')
    expect(url.searchParams.get('geometries')).toBe('geojson')
    expect(url.searchParams.get('overview')).toBe('full')
    expect(preview).toEqual({
      route: [{ lat: 46.77, lon: 23.62 }, { lat: 46.775, lon: 23.63 }, { lat: 46.78, lon: 23.64 }],
      distanceM: 2100,
      durationS: 300,
    })
  })

  it('fails with the no-route message when Mapbox finds no route', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response(JSON.stringify({ routes: [] }))))
    await expect(fetchRoutePreview(origin, destination)).rejects.toThrow(NO_ROUTE_MESSAGE)
  })

  it('fails with the no-route message on an error status', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response('{}', { status: 422 })))
    await expect(fetchRoutePreview(origin, destination)).rejects.toThrow(NO_ROUTE_MESSAGE)
  })
})
