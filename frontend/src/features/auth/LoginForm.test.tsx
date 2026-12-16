import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AppRouter } from '../../app/AppRouter'
import { saveToken } from '../../auth/session'
import { fakeToken } from '../../test/tokens'

function respond(status: number, body?: unknown) {
  const fetchMock = vi.fn().mockResolvedValue(
    new Response(body === undefined ? null : JSON.stringify(body), { status }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function openLogin() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/login']}>
        <AppRouter />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('LoginForm', () => {
  it('logs a dispatcher in and opens the map', async () => {
    const user = userEvent.setup()
    const token = fakeToken('DISPATCHER', '00000000-0000-0000-0000-000000000001')
    respond(200, {
      token,
      userId: '00000000-0000-0000-0000-000000000001',
      role: 'DISPATCHER',
    })

    openLogin()
    await user.type(screen.getByLabelText('Email'), 'dispatcher@livetracking.test')
    await user.type(screen.getByLabelText('Password'), 'dispatcher-dev-1')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('heading', { name: 'Live map' })).toBeInTheDocument()
  })

  it('logs a driver in and opens the current ride', async () => {
    const user = userEvent.setup()
    const token = fakeToken('DRIVER', '00000000-0000-0000-0000-000000000011')
    respond(200, {
      token,
      userId: '00000000-0000-0000-0000-000000000011',
      role: 'DRIVER',
    })

    openLogin()
    await user.type(screen.getByLabelText('Email'), 'driver1@livetracking.test')
    await user.type(screen.getByLabelText('Password'), 'driver-dev-1')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('heading', { name: 'Current ride' })).toBeInTheDocument()
  })

  it('shows the server message when login fails', async () => {
    const user = userEvent.setup()
    respond(401, { status: 401, message: 'Invalid email or password.' })

    openLogin()
    await user.type(screen.getByLabelText('Email'), 'dispatcher@livetracking.test')
    await user.type(screen.getByLabelText('Password'), 'wrong')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password.')
  })

  it('sends a signed-in user away from the login page', () => {
    saveToken(fakeToken('DRIVER'))

    openLogin()

    expect(screen.getByRole('heading', { name: 'Current ride' })).toBeInTheDocument()
  })

  it('does not submit with an empty email', async () => {
    const user = userEvent.setup()
    const fetchMock = respond(200, {})

    openLogin()
    await user.type(screen.getByLabelText('Password'), 'secret')
    await user.click(screen.getByRole('button', { name: 'Log in' }))

    expect(fetchMock).not.toHaveBeenCalled()
  })
})
