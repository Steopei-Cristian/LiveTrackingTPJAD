import type { StompConfig } from '@stomp/stompjs'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Session } from '../../auth/session'
import { getPositionSnapshot, resetPositions } from './positionStore'
import { startLiveConnection } from './stompConnection'

const session: Session = { token: 'jwt-token', userId: 'driver-1', role: 'DRIVER', expiresAt: 9999999999 }

class FakeClient {
  activate = vi.fn()
  deactivate = vi.fn().mockResolvedValue(undefined)
  subscribe = vi.fn((_destination: string, _callback: (message: { body: string }) => void) => undefined)
}

afterEach(() => resetPositions())

describe('STOMP connection', () => {
  it('sends the token in CONNECT and subscribes the driver only to their destination', () => {
    const fake = new FakeClient()
    let configuration: StompConfig | undefined
    const states = vi.fn()
    const stop = startLiveConnection(session, states, (options) => { configuration = options; return fake })

    expect(configuration?.brokerURL).toContain('/ws')
    expect(configuration?.connectHeaders).toEqual({ Authorization: 'Bearer jwt-token' })
    expect(configuration?.reconnectDelay).toBeGreaterThan(0)
    expect(fake.activate).toHaveBeenCalledOnce()

    configuration?.onConnect?.({} as never)

    expect(fake.subscribe).toHaveBeenCalledWith('/topic/drivers/driver-1', expect.any(Function))
    expect(states).toHaveBeenCalledWith('connected')
    stop()
    expect(fake.deactivate).toHaveBeenCalledOnce()
  })

  it('subscribes dispatchers to the fleet topic and accepts valid position messages', () => {
    const fake = new FakeClient()
    let configuration: StompConfig | undefined
    startLiveConnection({ ...session, role: 'DISPATCHER' }, vi.fn(), (options) => { configuration = options; return fake })
    configuration?.onConnect?.({} as never)
    const callback = fake.subscribe.mock.calls[0][1]
    callback({ body: JSON.stringify({ vehicleId: 'v1', rideId: null, lat: 46, lon: 24, heading: 0, speedKmh: 0, recordedAt: '2026-12-13T10:00:00Z' }) })

    expect(fake.subscribe).toHaveBeenCalledWith('/topic/positions', expect.any(Function))
    expect(getPositionSnapshot().get('v1')?.lat).toBe(46)
  })

  it('ignores malformed broker bodies', () => {
    const fake = new FakeClient()
    let configuration: StompConfig | undefined
    startLiveConnection(session, vi.fn(), (options) => { configuration = options; return fake })
    configuration?.onConnect?.({} as never)
    fake.subscribe.mock.calls[0][1]({ body: '{broken' })

    expect(getPositionSnapshot().size).toBe(0)
  })
})
