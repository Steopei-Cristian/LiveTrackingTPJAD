import type { Role } from '../contracts/api'

/** An unsigned token with the same payload shape auth-service issues. For tests only. */
export function fakeToken(role: Role, userId = '00000000-0000-0000-0000-000000000001', expiresInS = 3600): string {
  const encode = (value: object) =>
    btoa(JSON.stringify(value)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
  const payload = { sub: userId, role, exp: Math.floor(Date.now() / 1000) + expiresInS }
  return `${encode({ alg: 'RS256', typ: 'JWT' })}.${encode(payload)}.signature`
}
