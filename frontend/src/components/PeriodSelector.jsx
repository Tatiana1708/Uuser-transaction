import { PERIODS, todayISO } from '../utils/dateRanges.js'

// The backend accepts 1 to 100 clients.
export const CLIENT_LIMITS = [5, 10, 20, 50, 100]

export default function PeriodSelector({
  value,
  onChange,
  customStart,
  customEnd,
  onCustomChange,
  validationMessage,
  limit,
  onLimitChange,
}) {
  const today = todayISO()

  return (
    <section className="card p-4 sm:p-5" aria-label="Sélection de la période">
       <div className="mb-3 flex flex-wrap items-baseline justify-between gap-2">
         <h2 className="text-sm font-semibold uppercase tracking-wide text-slate-500">Période</h2>
       </div>

      <div className="flex flex-wrap gap-2">
        {PERIODS.map((period) => {
          const active = value === period.value
          return (
            <button
              key={period.value}
              type="button"
              onClick={() => onChange(period.value)}
              aria-pressed={active}
              className={`period-button ${
                active
                  ? 'bg-emerald-600 text-white shadow-sm'
                  : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              {period.label}
            </button>
          )
        })}
      </div>

      {value === 'custom' && (
        <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:max-w-xl">
          <label className="block">
            <span className="mb-1 block text-xs font-medium text-slate-500">Du</span>
            <input
              type="date"
              value={customStart}
              max={customEnd || today}
              onChange={(event) => onCustomChange(event.target.value, customEnd)}
              className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/30"
            />
          </label>
          <label className="block">
            <span className="mb-1 block text-xs font-medium text-slate-500">Au</span>
            <input
              type="date"
              value={customEnd}
              min={customStart || undefined}
              max={today}
              onChange={(event) => onCustomChange(customStart, event.target.value)}
              className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/30"
            />
          </label>
        </div>
      )}

      {validationMessage && (
        <p className="mt-3 text-sm font-medium text-rose-600" role="alert">
          {validationMessage}
        </p>
      )}

      <div className="mt-4 flex flex-wrap items-center gap-2 border-t border-slate-200 pt-3">
        <label htmlFor="clients-limit" className="text-xs font-semibold uppercase tracking-wide text-slate-500">
          Nombre de clients
        </label>
        <select
          id="clients-limit"
          value={limit}
          onChange={(event) => onLimitChange(Number(event.target.value))}
          className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-800 shadow-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/30"
        >
          {CLIENT_LIMITS.map((option) => (
            <option key={option} value={option}>
              Top {option}
            </option>
          ))}
        </select>
{/*         <span className="text-xs text-slate-400">Classement limité aux N premiers clients</span> */}
      </div>
    </section>
  )
}
