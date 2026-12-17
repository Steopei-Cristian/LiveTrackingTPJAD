import type { Dayjs } from 'dayjs'

/** Preset period choices: the last 7 days, the last 30 days, all time, or a user-chosen date range. */
export type PeriodKind = 'LAST_7' | 'LAST_30' | 'ALL' | 'CUSTOM'

/** A reporting period for the statistics dashboard. */
export interface Period {
  /** Which preset, or CUSTOM for an explicit range. */
  kind: PeriodKind
  /** First day, `YYYY-MM-DD`; only set for CUSTOM. */
  from?: string
  /** Last day, `YYYY-MM-DD`; only set for CUSTOM. */
  to?: string
}

// Day format of the `from` and `to` query parameters of /api/stats.
const DATE_FORMAT = 'YYYY-MM-DD'

/**
 * Converts a period into the `from`/`to` query values of `/api/stats`; none for all time.
 *
 * @param period the selected period.
 * @param today the current day, passed in so the result is deterministic in tests.
 * @returns `{ from, to }` as `YYYY-MM-DD`, both inclusive; `{}` for ALL; the stored dates for CUSTOM.
 */
export function periodRange(period: Period, today: Dayjs): {
  /** First day of the range, `YYYY-MM-DD`; absent for all time. */
  from?: string
  /** Last day of the range, `YYYY-MM-DD`; absent for all time. */
  to?: string
} {
  switch (period.kind) {
    // Ranges include today, so 7 days means today and the 6 days before it.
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
