import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import { type FormEvent, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ApiError } from '../../api/http'
import { homeFor } from '../../app/paths'
import { FleetSymbol } from '../../components/FleetSymbol'
import { motion, shadow } from '../../theme/tokens'
import { login } from './authApi'

/**
 * Email and password form for the login page. It validates that both fields are filled, calls
 * {@link login}, then navigates to the role's home page. A failed login shows the backend's message
 * (for example for wrong credentials) and any other failure shows a generic one.
 *
 * @returns The login screen.
 */
export function LoginForm() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmedEmail = email.trim()
    if (!trimmedEmail || !password.trim()) {
      setError('Enter your email and password.')
      return
    }

    setError(null)
    setSubmitting(true)
    try {
      const response = await login({ email: trimmedEmail, password })
      navigate(homeFor(response.role), { replace: true })
    } catch (err: unknown) {
      if (err instanceof ApiError) {
        setError(err.message)
      } else {
        setError('Something went wrong. Please try again.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        p: 2,
        bgcolor: 'background.default',
      }}
    >
      <Box sx={{ width: '100%', maxWidth: 400, animation: `lt-pop ${motion.slow}ms ${motion.ease}` }}>
        <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center', justifyContent: 'center', mb: 3 }}>
          <FleetSymbol state="busy" size={22} title="" />
          <Typography component="span" sx={{ fontWeight: 700, fontSize: '1.25rem', letterSpacing: '-0.01em' }}>
            Live Tracking
          </Typography>
        </Stack>
        <Paper variant="outlined" sx={{ p: 4, boxShadow: shadow.raised }}>
          <Stack component="form" noValidate onSubmit={handleSubmit} spacing={2.5}>
            <Box>
              <Typography variant="h5" component="h1">
                Log in
              </Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                Follow the fleet around Cluj-Napoca live.
              </Typography>
            </Box>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField
              id="login-email"
              label="Email"
              type="email"
              autoComplete="email"
              fullWidth
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              disabled={submitting}
            />
            <TextField
              id="login-password"
              label="Password"
              type="password"
              autoComplete="current-password"
              fullWidth
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              disabled={submitting}
            />
            <Button type="submit" variant="contained" size="large" disabled={submitting}>
              {submitting ? 'Logging in…' : 'Log in'}
            </Button>
          </Stack>
        </Paper>
      </Box>
    </Box>
  )
}
