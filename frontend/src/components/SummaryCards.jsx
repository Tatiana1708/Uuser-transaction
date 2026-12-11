import { formatAmount, formatNumber } from '../utils/format.js'

function Card({ label, value, hint, accent, icon }) {
  return (
    <div className="card relative overflow-hidden p-4 sm:p-5">
      <span className={`absolute inset-y-0 left-0 w-1 ${accent}`} aria-hidden="true" />
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
          <p className="mt-2 truncate text-2xl font-bold tabular-nums text-slate-900" title={value}>
            {value}
          </p>
          {hint && <p className="mt-1 text-xs text-slate-400">{hint}</p>}
        </div>
        <div className="shrink-0 rounded-lg bg-slate-50 p-2 text-slate-500" aria-hidden="true">
          {icon}
        </div>
      </div>
    </div>
  )
}

export default function SummaryCards({ summary }) {
  const transactions = summary?.totalTransactions
  const amount = summary?.totalAmount
  const clients = summary?.uniqueClients

  return (
    <section aria-label="Résumé de la période" className="grid gap-3 sm:grid-cols-3">
      <Card
        label="Transactions réussies"
        value={formatNumber(transactions)}
        hint="Statut Success uniquement"
        accent="bg-emerald-500"
        icon={
          <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
            <path strokeLinecap="round" strokeLinejoin="round" d="M3 7h18M3 12h18M3 17h10" />
          </svg>
        }
      />
      <Card
        label="Montant global"
        value={formatAmount(amount)}
        hint="Somme des transactions réussies"
        accent="bg-sky-500"
        icon={
          <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 3v18m4-14H9.5a2.5 2.5 0 0 0 0 5H14a2.5 2.5 0 0 1 0 5H7" />
          </svg>
        }
      />
      <Card
        label="Clients uniques"
        value={formatNumber(clients)}
        hint="Noms normalisés"
        accent="bg-amber-500"
        icon={
          <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
            <path strokeLinecap="round" strokeLinejoin="round" d="M16 19v-1a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v1M9 10a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm13 9v-1a4 4 0 0 0-3-3.87M16 3.13A4 4 0 0 1 16 11" />
          </svg>
        }
      />
    </section>
  )
}
