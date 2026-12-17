import type { Dayjs } from 'dayjs'

export type PeriodKind = 'LAST_7' | 'LAST_30' | 'ALL' | 'CUSTOM'

/** from and to are YYYY-MM-DD and only set for CUSTOM. */
export interface Period {
  kind: PeriodKind
  from?: string
  to?: string
}

const DATE_FORMAT = 'YYYY-MM-DD'

/** The from/to query values of a period; none for all time. */
export function periodRange(period: Period, today: Dayjs): { from?: string; to?: string } {
  switch (period.kind) {
    case 'LAST_7':
      return { from: today.subtract(6, 'day').format(DATE_FORMAT), to: today.format(DATE_FORMAT) }
    case 'LAST_30':
      return { from: today.subtract(29, 'day').format(DATE_FORMAT), to: today.format(DATE_FORMAT) }
    case 'ALL':
      return {}
    case 'CUSTOM':
      return { from: period.from, to: period.to }
  }
}
