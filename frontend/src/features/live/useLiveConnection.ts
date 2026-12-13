import { useEffect, useState } from 'react'
import { getSession, type Session } from '../../auth/session'
import { startLiveConnection, type LiveConnectionState } from './stompConnection'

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
