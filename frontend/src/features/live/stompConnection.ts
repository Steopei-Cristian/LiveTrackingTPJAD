import { Client, type StompConfig } from '@stomp/stompjs'
import type { Session } from '../../auth/session'
import { config } from '../../config'
import { topics, type PositionMessage } from '../../contracts/live'
import { isPositionMessage, updatePosition } from './positionStore'

/**
 * Lifecycle of the live WebSocket: `connecting` before the first CONNECTED frame, `connected` while
 * subscribed, `reconnecting` after an error or close (the client retries automatically) and
 * `disconnected` after an explicit stop.
 */
export type LiveConnectionState = 'connecting' | 'connected' | 'reconnecting' | 'disconnected'

// The subset of the stompjs Client used here, so tests can inject a fake.
interface StompClientLike {
  activate(): void
  deactivate(): Promise<void>
  subscribe(destination: string, callback: (message: { body: string }) => void): unknown
}

/** Builds a STOMP client from a configuration; the default creates a real `@stomp/stompjs` `Client`, tests pass a fake. */
export type StompFactory = (configuration: StompConfig) => StompClientLike

/**
 * Opens the live-position WebSocket (`config.wsUrl`) and subscribes to one topic for the session's
 * role: `/topic/positions` (every truck) for a DISPATCHER, `/topic/drivers/{userId}` (own truck)
 * for a DRIVER. The JWT is sent in the STOMP CONNECT header `Authorization: Bearer <token>`.
 *
 * Resilience: the client reconnects every 5 s after a failure and exchanges heartbeats every 10 s
 * in both directions. Each message body is parsed as JSON and passed to the position store;
 * malformed bodies are ignored.
 *
 * @param session authenticated session supplying the token, role and user id.
 * @param setState callback that receives each {@link LiveConnectionState} change.
 * @param factory creates the STOMP client; injectable for tests.
 * @returns a cleanup function that reports `disconnected` and deactivates the client.
 */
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
