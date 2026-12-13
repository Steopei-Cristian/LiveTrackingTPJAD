import { afterEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../auth/session'
import { fakeToken } from '../test/tokens'
import { ApiError, api } from './http'

function respond(status: number, body?: unknown) {
  const fetchMock = vi.fn().mockResolvedValue(
    new Response(body === undefined ? null : JSON.stringify(body), { status }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('api', () => {
  it('sends the stored token and a JSON body', async () => {
    const token = fakeToken('DISPATCHER')
    saveToken(token)
    const fetchMock = respond(200, { id: 'v1' })

    const result = await api<{ id: string }>('/api/vehicles', { method: 'POST', body: { plate: 'CJ-01-TRK' } })

    expect(result).toEqual({ id: 'v1' })
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('http://localhost:8080/api/vehicles')
    expect(init.method).toBe('POST')
    expect(init.headers.Authorization).toBe(`Bearer ${token}`)
    expect(init.body).toBe('{"plate":"CJ-01-TRK"}')
  })

  it('resolves with undefined for an empty body', async () => {
    respond(204)

    await expect(api('/api/vehicles/v1', { method: 'DELETE' })).resolves.toBeUndefined()
  })

  it('rejects with the status and message of the error body', async () => {
    respond(409, { status: 409, message: 'The truck is already on a ride.' })

    const error = await api('/api/rides/r1/start', { method: 'POST' }).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 409, message: 'The truck is already on a ride.' })
  })

  it('rejects with status 0 when the server cannot be reached', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    await expect(api('/api/vehicles')).rejects.toMatchObject({ status: 0 })
  })
})
