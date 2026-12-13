import { afterEach, describe, expect, it, vi } from 'vitest'
import { searchAddress } from './geocoding'

describe('searchAddress', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('returns no results for fewer than 3 characters without calling Mapbox', async () => {
    const fetchMock = vi.fn()
    vi.stubGlobal('fetch', fetchMock)

    expect(await searchAddress('cl')).toEqual([])
    expect(await searchAddress('  ab ')).toEqual([])
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('maps features to places with latitude and longitude the right way round', async () => {
    const fetchMock = vi.fn(async (_input: RequestInfo | URL) =>
      new Response(
        JSON.stringify({
          type: 'FeatureCollection',
          features: [
            {
              geometry: { type: 'Point', coordinates: [23.6236, 46.7712] },
              properties: {
                full_address: 'Piata Unirii 1, Cluj-Napoca, Romania',
                name: 'Piata Unirii 1',
              },
            },
            {
              geometry: { type: 'Point', coordinates: [23.59, 46.76] },
              properties: {
                name: 'Cluj-Napoca',
                place_formatted: 'Cluj, Romania',
              },
            },
          ],
        }),
        { status: 200 },
      ),
    )
    vi.stubGlobal('fetch', fetchMock)

    const results = await searchAddress('Piata Unirii')

    expect(fetchMock).toHaveBeenCalledTimes(1)
    expect(String(fetchMock.mock.calls[0][0])).toContain('/search/geocode/v6/forward')
    expect(results).toEqual([
      { lat: 46.7712, lon: 23.6236, label: 'Piata Unirii 1, Cluj-Napoca, Romania' },
      { lat: 46.76, lon: 23.59, label: 'Cluj-Napoca, Cluj, Romania' },
    ])
  })
})
