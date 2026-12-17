import { Navigate } from 'react-router-dom'
import { homeFor } from '../app/paths'
import { getSession } from '../auth/session'
import { LoginForm } from '../features/auth/LoginForm'

/**
 * Public login route. A visitor who already holds a valid session is redirected to their home page.
 *
 * @returns The login form, or a redirect.
 */
export function LoginPage() {
  const session = getSession()
  if (session) {
    return <Navigate to={homeFor(session.role)} replace />
  }
  return <LoginForm />
}
