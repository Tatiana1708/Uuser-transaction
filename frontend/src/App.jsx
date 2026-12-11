import { useEffect, useMemo, useState } from 'react'
import { fetchSummary, fetchTopClients } from './api/client.js'
import PeriodSelector from './components/PeriodSelector.jsx'
import SummaryCards from './components/SummaryCards.jsx'
import TopClientsTable from './components/TopClientsTable.jsx'
import LoadingSpinner from './components/LoadingSpinner.jsx'
import {
  getCustomRange,
  getPresetRange,
  isValidRange,
  todayISO,
} from './utils/dateRanges.js'
import { formatPeriod } from './utils/format.js'

export default function App() {
  const [preset, setPreset] = useState('today')
  const [limit, setLimit] = useState(10)
  const [customStart, setCustomStart] = useState(() => todayISO())
  const [customEnd, setCustomEnd] = useState(() => todayISO())
  const [top, setTop] = useState(null)
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [reloadKey, setReloadKey] = useState(0)

  const customRange = getCustomRange(customStart, customEnd)
  const range = useMemo(() => {
    if (preset === 'custom') return customRange
    return getPresetRange(preset)
  }, [preset, customRange?.start, customRange?.end]) // eslint-disable-line react-hooks/exhaustive-deps

  const rangeError =
    preset === 'custom' && !isValidRange(customStart, customEnd)
      ? 'La date de début doit être antérieure ou égale à la date de fin.'
      : null

  useEffect(() => {
    if (!range) {
      setLoading(false)
      return undefined
    }

    const controller = new AbortController()
    setLoading(true)
    setError(null)

    Promise.all([
      fetchTopClients({ ...range, limit, signal: controller.signal }),
      fetchSummary({ ...range, signal: controller.signal }),
    ])
      .then(([topResponse, summaryResponse]) => {
        if (controller.signal.aborted) return
        setTop(topResponse)
        setSummary(summaryResponse)
      })
      .catch((err) => {
        if (err.name === 'AbortError' || controller.signal.aborted) return
        setError(err.message || 'Une erreur est survenue.')
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })

    return () => controller.abort()
  }, [range?.start, range?.end, limit, reloadKey]) // eslint-disable-line react-hooks/exhaustive-deps

  function retry() {
    setReloadKey((key) => key + 1)
  }

  return (
    <div className="min-h-screen">
      <header className="bg-gradient-to-br from-slate-900 via-slate-900 to-emerald-950">
        <div className="mx-auto flex max-w-6xl flex-col gap-3 px-4 py-7 sm:flex-row sm:items-center sm:justify-between sm:px-6 sm:py-8">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-500/15 ring-1 ring-emerald-400/30">
              <svg
                className="h-6 w-6 text-emerald-400"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <path strokeLinecap="round" strokeLinejoin="round" d="M4 19V5m0 14h16M8 15l3-4 3 2 4-6" />
              </svg>
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-tight text-white sm:text-2xl">Top Clients</h1>
              <p className="text-sm text-slate-400">Transactions réussies par période</p>
            </div>
          </div>
          <div className="flex items-center gap-2 text-xs text-slate-400">
            <span className="inline-flex h-2 w-2 rounded-full bg-emerald-400" aria-hidden="true" />
            <span>Source : transactions.csv</span>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl space-y-4 px-4 py-5 sm:px-6 sm:py-7">
        <PeriodSelector
          value={preset}
          onChange={setPreset}
          customStart={customStart}
          customEnd={customEnd}
          onCustomChange={(start, end) => {
            setCustomStart(start)
            setCustomEnd(end)
            setPreset('custom')
          }}
          validationMessage={rangeError}
          limit={limit}
          onLimitChange={setLimit}
        />

        {error && (
          <div
            className="flex flex-col gap-3 rounded-xl border border-rose-200 bg-rose-50 p-4 sm:flex-row sm:items-center sm:justify-between"
            role="alert"
          >
            <div className="flex items-start gap-3">
              <svg
                className="mt-0.5 h-5 w-5 shrink-0 text-rose-600"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <circle cx="12" cy="12" r="9" />
                <path strokeLinecap="round" d="M12 8v5m0 3h.01" />
              </svg>
              <div>
                <p className="font-semibold text-rose-900">Impossible de charger les données</p>
                <p className="mt-0.5 text-sm text-rose-700">{error}</p>
              </div>
            </div>
            <button
              type="button"
              onClick={retry}
              className="shrink-0 self-start rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-rose-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-rose-500 focus-visible:ring-offset-2 sm:self-auto"
            >
              Réessayer
            </button>
          </div>
        )}

        {loading && !error && <LoadingSpinner />}

        {!loading && !error && range && (
          <>
            <SummaryCards summary={summary} />

            <section className="card overflow-hidden" aria-label="Classement des clients">
              <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-slate-200 px-4 py-4 sm:px-5">
                <div>
                  <h2 className="text-base font-semibold text-slate-800">Classement des clients</h2>
                  <p className="mt-0.5 text-xs text-slate-500">{formatPeriod(range.start, range.end)}</p>
                </div>
                <p className="text-xs text-slate-400">
                  Top {top?.clients?.length ?? 0}
                  {summary?.uniqueClients ? ` sur ${summary.uniqueClients} clients` : ''}
                </p>
              </div>

              <TopClientsTable clients={top?.clients ?? []} />
            </section>

            <p className="pb-2 text-center text-xs text-slate-400">
              Montants en FCFA · les identifiants numériques et les noms préfixés sont fusionnés
              par client
            </p>
          </>
        )}

        {!loading && !range && !rangeError && (
          <p className="text-center text-sm text-slate-500">Choisissez une période valide.</p>
        )}
      </main>
    </div>
  )
}
