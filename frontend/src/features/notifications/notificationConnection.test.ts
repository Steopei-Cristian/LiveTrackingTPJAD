import type { StompConfig } from '@stomp/stompjs'
import { describe, expect, it, vi } from 'vitest'
import type { Session } from '../../auth/session'
import type { NotificationResponse } from '../../contracts/api'
import { startNotificationConnection } from './notificationConnection'

const session: Session = { token: 'jwt-token', userId: 'u1', role: 'DISPATCHER', expiresAt: 9999999999 }

const notification: NotificationResponse = {
  id: 'n1',
  type: 'RIDE_STARTED',
  rideId: 'r1',
  vehicleId: 'v1',
  title: 'Ride started',
  body: 'Andrei Pop · CJ-02-TRK · A → B',
  createdAt: '2026-12-16T14:05:01Z',
  read: false,
}

class FakeClient {
  activate = vi.fn()
  deactivate = vi.fn().mockResolvedValue(undefined)
  subscribe = vi.fn((_destination: string, _callback: (message: { body: string }) => void) => undefined)
}

function connect(onNotification = vi.fn()) {
  const fake = new FakeClient()
  let configuration: StompConfig | undefined
  const stop = startNotificationConnection(session, onNotification, (options) => {
    configuration = options
    return fake
  })
  return { fake, configuration: configuration!, stop, onNotification }
}

describe('notification connection', () => {
  it('sends the bearer token and subscribes only to the notifications topic', () => {
    const { fake, configuration, stop } = connect()

    expect(configuration.connectHeaders).toEqual({ Authorization: 'Bearer jwt-token' })
    expect(fake.activate).toHaveBeenCalledOnce()
    configuration.onConnect?.({} as never)

    expect(fake.subscribe).toHaveBeenCalledTimes(1)
    expect(fake.subscribe).toHaveBeenCalledWith('/topic/notifications', expect.any(Function))
    stop()
    expect(fake.deactivate).toHaveBeenCalledOnce()
  })

  it('forwards a parsed notification', () => {
    const { fake, configuration, onNotification } = connect()
    configuration.onConnect?.({} as never)

    fake.subscribe.mock.calls[0][1]({ body: JSON.stringify(notification) })

    expect(onNotification).toHaveBeenCalledWith(notification)
  })

  it('ignores malformed bodies', () => {
    const { fake, configuration, onNotification } = connect()
    configuration.onConnect?.({} as never)
    const callback = fake.subscribe.mock.calls[0][1]

    callback({ body: '{broken' })
    callback({ body: JSON.stringify({ hello: 'world' }) })
    callback({ body: 'null' })

    expect(onNotification).not.toHaveBeenCalled()
  })
})
