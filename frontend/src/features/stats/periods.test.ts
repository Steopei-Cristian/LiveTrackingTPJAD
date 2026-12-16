import dayjs from 'dayjs'
import { describe, expect, it } from 'vitest'
import { periodRange } from './periods'

const today = dayjs('2026-12-16')

describe('periodRange', () => {
  it('last 7 days is today and the 6 days before it', () => {
    expect(periodRange({ kind: 'LAST_7' }, today)).toEqual({ from: '2026-12-10', to: '2026-12-16' })
  })

  it('last 30 days is today and the 29 days before it', () => {
    expect(periodRange({ kind: 'LAST_30' }, today)).toEqual({ from: '2026-11-17', to: '2026-12-16' })
  })

  it('all time sends no dates', () => {
    expect(periodRange({ kind: 'ALL' }, today)).toEqual({})
  })

  it('a custom range sends its own dates', () => {
    expect(periodRange({ kind: 'CUSTOM', from: '2026-12-01', to: '2026-12-05' }, today))
      .toEqual({ from: '2026-12-01', to: '2026-12-05' })
  })
})
