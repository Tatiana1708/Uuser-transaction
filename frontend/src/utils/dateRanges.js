/**
 * Date helpers that stay in the user's LOCAL timezone.
 *
 * Why not toISOString()? It converts to UTC. At 00:30 in a UTC+1 country,
 * toISOString().slice(0, 10) returns yesterday. That would make "Aujourd'hui"
 * wrong, so we build the YYYY-MM-DD string from local getters instead.
 */

export const PERIODS = [
  { value: 'today', label: "Aujourd'hui" },
  { value: 'yesterday', label: 'Hier' },
  { value: 'last7', label: '7 derniers jours' },
  { value: 'last28', label: '28 derniers jours' },
  { value: 'custom', label: 'Plage personnalisée' },
]

/** Local date -> "YYYY-MM-DD". */
export function toISODate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** "YYYY-MM-DD" -> local Date at 00:00 (avoids the UTC parsing of new Date("...")). */
export function parseISODate(iso) {
  if (!iso) return null
  const [year, month, day] = iso.split('-').map(Number)
  if (!year || !month || !day) return null
  return new Date(year, month - 1, day)
}

/** Adds days without mutating the input. */
export function addDays(date, days) {
  const copy = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  copy.setDate(copy.getDate() + days)
  return copy
}

export function todayISO(now = new Date()) {
  return toISODate(now)
}

/**
 * Returns an inclusive { start, end } range.
 * "7 derniers jours" and "28 derniers jours" EXCLUDE today:
 *   end   = today - 1 day
 *   start = end - (N - 1) days
 * So "7 derniers jours" always contains exactly 7 complete days.
 */
export function getPresetRange(preset, now = new Date()) {
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())

  switch (preset) {
    case 'today':
      return { start: toISODate(today), end: toISODate(today) }

    case 'yesterday': {
      const yesterday = addDays(today, -1)
      return { start: toISODate(yesterday), end: toISODate(yesterday) }
    }

    case 'last7': {
      const end = addDays(today, -1)
      const start = addDays(end, -6)
      return { start: toISODate(start), end: toISODate(end) }
    }

    case 'last28': {
      const end = addDays(today, -1)
      const start = addDays(end, -27)
      return { start: toISODate(start), end: toISODate(end) }
    }

    default:
      return { start: toISODate(today), end: toISODate(today) }
  }
}

export function isValidRange(start, end) {
  if (!start || !end) return false
  return start <= end
}

/** Builds inclusive ranges for custom inputs; returns null when invalid. */
export function getCustomRange(start, end) {
  if (!isValidRange(start, end)) return null
  return { start, end }
}
