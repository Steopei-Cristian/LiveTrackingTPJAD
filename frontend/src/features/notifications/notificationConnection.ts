import { Client, type StompConfig } from '@stomp/stompjs'
import type { Session } from '../../auth/session'
import { config } from '../../config'
import type { NotificationResponse } from '../../contracts/api'
import { topics } from '../../contracts/live'
import type { StompFactory } from '../live/stompConnection'

// Type guard for the `/topic/notifications` payload (NotificationResponse); `vehicleId` is optional and not checked.
function isNotification(value: unknown): value is NotificationResponse {
  if (typeof value !== 'object' || value === null) return false
  const n = value as Record<string, unknown>
  return (
    typeof n.id === 'string' &&
    typeof n.type === 'string' &&
    typeof n.rideId === 'string' &&
    typeof n.title === 'string' &&
    typeof n.body === 'string' &&
    typeof n.createdAt === 'string' &&
    typeof n.read === 'boolean'
  )
}

/**
 * Opens an authenticated STOMP connection for the dispatcher and subscribes only to the
 * notifications topic (`/topic/notifications`, dispatchers only). The JWT is sent in the CONNECT
 * header `Authorization: Bearer <token>`; the client reconnects every 5 s and uses 10 s heartbeats in
 * both directions. Each frame body is parsed as JSON and passed on if it is a well-formed
 * notification; malformed frames are ignored.
 *
 * @param session authenticated session supplying the token.
 * @param onNotification called with every live notification received.
 * @param factory creates the STOMP client; injectable for tests.
 * @returns a function that deactivates the connection.
 */
export function startNotificationConnection(
  session: Session,
  onNotification: (notification: NotificationResponse) => void,
  factory: StompFactory = (configuration) => new Client(configuration),
): () => void {
  let client: ReturnType<StompFactory>
  const configuration: StompConfig = {
    brokerURL: config.wsUrl,
    connectHeaders: { Authorization: `Bearer ${session.token}` },
    reconnectDelay: 5000,
    heartbeatIncoming: 10_000,
    heartbeatOutgoing: 10_000,
    debug: () => undefined,
    onConnect: () => {
      client.subscribe(topics.notifications, (frame) => {
        try {
          const payload: unknown = JSON.parse(frame.body)
          if (isNotification(payload)) onNotification(payload)
        } catch {
          // Ignore malformed broker payloads; the stored list is the source of truth.
        }
      })
    },
  }
  client = factory(configuration)
  client.activate()
  return () => {
    void client.deactivate()
  }
}
