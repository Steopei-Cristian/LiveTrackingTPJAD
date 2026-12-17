import dayjs from 'dayjs'
import 'dayjs/locale/ro'

/** Locale for the date pickers: Romanian day-first dates (DD.MM.YYYY). */
export const DATE_LOCALE = 'ro'

/** A date and time the way people in Romania write it: 17.12.2026 14:05. */
export function formatDateTime(value: string | Date): string {
  return dayjs(value).format('DD.MM.YYYY HH:mm')
}

/** A short day label for chart axes: 17.12. */
export function formatDay(value: string): string {
  return dayjs(value).format('DD.MM')
}
