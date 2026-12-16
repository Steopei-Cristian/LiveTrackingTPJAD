import { describe, expect, it } from 'vitest'
import { timeAgo } from './timeAgo'

const now = new Date('2026-12-16T14:00:00Z')

describe('timeAgo', () => {
  it('says just now under a minute', () => {
    expect(timeAgo('2026-12-16T13:59:30Z', now)).toBe('just now')
  })

  it('counts minutes', () => {
    expect(timeAgo('2026-12-16T13:57:00Z', now)).toBe('3 min ago')
  })

  it('counts hours', () => {
    expect(timeAgo('2026-12-16T12:00:00Z', now)).toBe('2 h ago')
  })

  it('counts days', () => {
    expect(timeAgo('2026-12-13T14:00:00Z', now)).toBe('3 d ago')
  })

  it('treats a time in the future as just now', () => {
    expect(timeAgo('2026-12-16T14:05:00Z', now)).toBe('just now')
  })
})
