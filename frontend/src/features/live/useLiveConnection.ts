import { useEffect, useState } from 'react'
import { getSession, type Session } from '../../auth/session'
import { startLiveConnection, type LiveConnectionState } from './stompConnection'

/**
 * Keeps the live STOMP connection open for as long as a component using it is mounted and a user
 * is logged in. It reconnects when the token, role or user changes. No HTTP request or query key is
 * involved; incoming positions go to the position store, read with `useLivePositions`.
 *
 * @returns the current connection state; `disconnected` when there is no session.
 */
export function useLiveConnection(): LiveConnectionState {
  const session = getSession()
  const token = session?.token
  const role = session?.role
  const userId = session?.userId
  const [state, setState] = useState<LiveConnectionState>(session ? 'connecting' : 'disconnected')

  useEffect(() => {
    if (!token || !role || !userId) return
    const activeSession: Session = { token, role, userId, expiresAt: 0 }
    return startLiveConnection(activeSession, setState)
  }, [token, role, userId])

  return session ? state : 'disconnected'
}
