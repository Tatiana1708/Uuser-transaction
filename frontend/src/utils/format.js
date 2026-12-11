const numberFormatter = new Intl.NumberFormat('fr-FR', {
  maximumFractionDigits: 0,
})

export function formatNumber(value) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '—'
  }
  return numberFormatter.format(Number(value))
}

/** 1234567 -> "1 234 567 FCFA" (the space is a French thousands separator). */
export function formatAmount(value) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '—'
  }
  return `${numberFormatter.format(Number(value))} FCFA`
}

const dateFormatter = new Intl.DateTimeFormat('fr-FR', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
})

export function formatDate(iso) {
  if (!iso) return '—'
  const [year, month, day] = iso.split('-').map(Number)
  if (!year || !month || !day) return iso
  return dateFormatter.format(new Date(year, month - 1, day))
}

/** "01 janv. 2026" or "01 janv. 2026 → 15 janv. 2026" for a custom range. */
export function formatPeriod(start, end) {
  if (!start || !end) return '—'
  if (start === end) return formatDate(start)
  return `${formatDate(start)} → ${formatDate(end)}`
}
