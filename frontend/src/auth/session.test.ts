import { describe, expect, it } from 'vitest'
import { fakeToken } from '../test/tokens'
import { clearSession, getSession, saveToken } from './session'

describe('session', () => {
  it('is null when nothing is stored', () => {
    expect(getSession()).toBeNull()
  })

  it('reads user id and role from a stored token', () => {
    const token = fakeToken('DRIVER', '00000000-0000-0000-0000-000000000011')
    saveToken(token)

    expect(getSession()).toMatchObject({
      token,
      userId: '00000000-0000-0000-0000-000000000011',
      role: 'DRIVER',
    })
  })

  it('is null for an expired token', () => {
    saveToken(fakeToken('DISPATCHER', undefined, -1))

    expect(getSession()).toBeNull()
  })

  it('is null for a malformed token', () => {
    saveToken('not-a-jwt')

    expect(getSession()).toBeNull()
  })

  it('is null after clearSession', () => {
    saveToken(fakeToken('DISPATCHER'))
    clearSession()

    expect(getSession()).toBeNull()
  })
})
