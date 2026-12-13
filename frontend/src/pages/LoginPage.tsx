import { Navigate } from 'react-router-dom'
import { homeFor } from '../app/paths'
import { getSession } from '../auth/session'
import { LoginForm } from '../features/auth/LoginForm'

export function LoginPage() {
  const session = getSession()
  if (session) {
    return <Navigate to={homeFor(session.role)} replace />
  }
  return <LoginForm />
}
