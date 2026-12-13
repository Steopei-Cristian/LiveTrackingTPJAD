import { Client, type StompConfig } from '@stomp/stompjs'
import type { Session } from '../../auth/session'
import { config } from '../../config'
import { topics, type PositionMessage } from '../../contracts/live'
import { isPositionMessage, updatePosition } from './positionStore'

export type LiveConnectionState = 'connecting' | 'connected' | 'reconnecting' | 'disconnected'

interface StompClientLike {
  activate(): void
  deactivate(): Promise<void>
  subscribe(destination: string, callback: (message: { body: string }) => void): unknown
}

export type StompFactory = (configuration: StompConfig) => StompClientLike

/** Creates an authenticated connection and subscribes only to the destination for this role. */
export function startLiveConnection(
  session: Session,
  setState: (state: LiveConnectionState) => void,
  factory: StompFactory = (configuration) => new Client(configuration),
): () => void {
  const destination = session.role === 'DISPATCHER' ? topics.positions : topics.driver(session.userId)
  let client: StompClientLike
  const configuration: StompConfig = {
    brokerURL: config.wsUrl,
    connectHeaders: { Authorization: `Bearer ${session.token}` },
    reconnectDelay: 5000,
    heartbeatIncoming: 10_000,
    heartbeatOutgoing: 10_000,
    debug: () => undefined,
    onConnect: () => {
      setState('connected')
      client.subscribe(destination, (frame) => {
        try {
          const payload: unknown = JSON.parse(frame.body)
          if (isPositionMessage(payload)) updatePosition(payload as PositionMessage)
        } catch {
          // Ignore malformed broker payloads; the next GPS update replaces it.
        }
      })
    },
    onStompError: () => setState('reconnecting'),
    onWebSocketClose: () => setState('reconnecting'),
    onWebSocketError: () => setState('reconnecting'),
    onDisconnect: () => setState('disconnected'),
  }
  client = factory(configuration)
  setState('connecting')
  client.activate()
  return () => {
    setState('disconnected')
    void client.deactivate()
  }
}
