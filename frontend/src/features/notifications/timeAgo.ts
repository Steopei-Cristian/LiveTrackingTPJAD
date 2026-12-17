/**
 * Relative time for a notification card: "just now", "3 min ago", "2 h ago", "3 d ago".
 *
 * @param iso ISO-8601 timestamp of the notification.
 * @param now the reference time, passed in so the result is deterministic in tests.
 * @returns the label; anything under a minute, a future time, or an unparseable date gives "just now".
 */
export function timeAgo(iso: string, now: Date): string {
  const seconds = Math.floor((now.getTime() - new Date(iso).getTime()) / 1000)
  // `!(x >= 60)` rather than `x < 60` so a NaN from an invalid date also falls into "just now".
  if (!(seconds >= 60)) return 'just now'
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return `${minutes} min ago`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours} h ago`
  return `${Math.floor(hours / 24)} d ago`
}
