import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { saveToken } from '../auth/session'
import { fakeToken } from '../test/tokens'
import { AppRouter } from './AppRouter'

function open(path: string) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[path]}>
        <AppRouter />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('AppRouter', () => {
  it('sends a visitor without a session to the login page', () => {
    open('/map')

    expect(screen.getByRole('heading', { name: 'Log in' })).toBeInTheDocument()
  })

  it('shows a dispatcher the map and the dispatcher navigation', () => {
    saveToken(fakeToken('DISPATCHER'))
    open('/map')

    expect(screen.getByRole('heading', { name: 'Live map' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Vehicles' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'History' })).not.toBeInTheDocument()
  })

  it('sends a driver who opens a dispatcher route to their current ride', () => {
    saveToken(fakeToken('DRIVER'))
    open('/vehicles')

    expect(screen.getByRole('heading', { name: 'Current ride' })).toBeInTheDocument()
  })

  it('sends a dispatcher who opens a driver route to the map', () => {
    saveToken(fakeToken('DISPATCHER'))
    open('/history')

    expect(screen.getByRole('heading', { name: 'Live map' })).toBeInTheDocument()
  })

  it('sends an unknown path to the home of the signed-in role', () => {
    saveToken(fakeToken('DRIVER'))
    open('/nowhere')

    expect(screen.getByRole('heading', { name: 'Current ride' })).toBeInTheDocument()
  })
})
