import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { saveToken } from '../../auth/session'
import type { DriverResponse } from '../../contracts/api'
import { DriversPage } from '../../pages/DriversPage'
import { fakeToken } from '../../test/tokens'

type Handler = (init: RequestInit | undefined) => { status: number; body?: unknown }

const andrei: DriverResponse = {
  id: 'd1',
  userId: 'u1',
  name: 'Andrei Pop',
  phone: '+40 700 000 011',
  licenceNo: 'CJ-C-000011',
  free: true,
}

let routes: Record<string, Handler>
let fetchMock: ReturnType<typeof vi.fn>

function stubFetch() {
  fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${new URL(String(input)).pathname}`
    const handler = routes[key]
    if (!handler) return new Response(JSON.stringify({ status: 404, message: 'no route' }), { status: 404 })
    const { status, body } = handler(init)
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal('fetch', fetchMock)
}

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <DriversPage />
    </QueryClientProvider>,
  )
}

function callsTo(method: string, path: string) {
  return fetchMock.mock.calls.filter(
    ([input, init]) => (init?.method ?? 'GET') === method && new URL(String(input)).pathname === path,
  )
}

type User = ReturnType<typeof userEvent.setup>

/** Pastes into a field: one input event instead of one per character, so tests stay fast. */
async function fill(user: User, field: HTMLElement, value: string) {
  await user.click(field)
  await user.paste(value)
}

async function fillNewDriver(user: User, password: string) {
  await user.click(screen.getByRole('button', { name: 'Add driver' }))
  await fill(user, screen.getByLabelText(/Email/), 'ion@livetracking.test')
  await fill(user, screen.getByLabelText(/Password/), password)
  await fill(user, screen.getByLabelText(/Name/), 'Ion Pop')
  await fill(user, screen.getByLabelText(/Phone/), '+40 700 111 222')
  await fill(user, screen.getByLabelText(/Licence number/), 'CJ-C-123')
}

describe('DriversPage', () => {
  beforeEach(() => {
    saveToken(fakeToken('DISPATCHER'))
    routes = { 'GET /api/drivers': () => ({ status: 200, body: [andrei] }) }
    stubFetch()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('lists drivers', async () => {
    renderPage()

    const row = (await screen.findByText('Andrei Pop')).closest('tr')!
    expect(within(row).getByText('+40 700 000 011')).toBeInTheDocument()
    expect(within(row).getByText('CJ-C-000011')).toBeInTheDocument()
    expect(within(row).getByText('Free')).toBeInTheDocument()
  })

  it('creates a driver with a login', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/drivers'] = () => ({ status: 201, body: { ...andrei, id: 'd2', name: 'Ion Pop' } })
    renderPage()
    await screen.findByText('Andrei Pop')

    await fillNewDriver(user, 'secret123')
    await user.click(screen.getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('POST', '/api/drivers')).toHaveLength(1))
    const [, init] = callsTo('POST', '/api/drivers')[0]
    expect(JSON.parse(String(init?.body))).toEqual({
      email: 'ion@livetracking.test',
      password: 'secret123',
      name: 'Ion Pop',
      phone: '+40 700 111 222',
      licenceNo: 'CJ-C-123',
    })
  })

  it('rejects a password shorter than 8 characters', async () => {
    const user = userEvent.setup({ delay: null })
    renderPage()
    await screen.findByText('Andrei Pop')

    await fillNewDriver(user, '1234567')
    await user.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByText('Password must be at least 8 characters.')).toBeInTheDocument()
    expect(callsTo('POST', '/api/drivers')).toHaveLength(0)
  })

  it('edits a driver without asking for a password', async () => {
    const user = userEvent.setup({ delay: null })
    routes['PUT /api/drivers/d1'] = (init) => ({
      status: 200,
      body: { ...andrei, ...JSON.parse(String(init?.body)) },
    })
    renderPage()
    await screen.findByText('Andrei Pop')

    await user.click(screen.getByRole('button', { name: 'Edit' }))
    const dialog = screen.getByRole('dialog')
    expect(within(dialog).queryByLabelText(/Email/)).not.toBeInTheDocument()
    expect(within(dialog).queryByLabelText(/Password/)).not.toBeInTheDocument()

    const phone = within(dialog).getByLabelText(/Phone/)
    await user.clear(phone)
    await fill(user, phone, '+40 799 999 999')
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))

    await waitFor(() => expect(callsTo('PUT', '/api/drivers/d1')).toHaveLength(1))
    const [, init] = callsTo('PUT', '/api/drivers/d1')[0]
    expect(JSON.parse(String(init?.body))).toEqual({
      name: 'Andrei Pop',
      phone: '+40 799 999 999',
      licenceNo: 'CJ-C-000011',
    })
  })

  it('shows the server message when the email is taken', async () => {
    const user = userEvent.setup({ delay: null })
    routes['POST /api/drivers'] = () => ({
      status: 409,
      body: { status: 409, message: 'A user with this email already exists.' },
    })
    renderPage()
    await screen.findByText('Andrei Pop')

    await fillNewDriver(user, 'secret123')
    await user.click(screen.getByRole('button', { name: 'Save' }))

    const dialog = screen.getByRole('dialog')
    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      'A user with this email already exists.',
    )
  })
})
