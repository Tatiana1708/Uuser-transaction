import { formatAmount, formatNumber } from '../utils/format.js'

const WALLET_STYLES = {
  'mtn-momo': 'bg-yellow-50 text-yellow-800 ring-yellow-200',
  'orange-money': 'bg-orange-50 text-orange-700 ring-orange-200',
}

function WalletBadge({ wallet }) {
  const style = WALLET_STYLES[wallet?.toLowerCase()] || 'bg-slate-100 text-slate-600 ring-slate-200'
  return (
    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${style}`}>
      {wallet}
    </span>
  )
}

function Rank({ position }) {
  const highlight =
    position === 1
      ? 'bg-amber-100 text-amber-800 ring-amber-200'
      : position === 2
        ? 'bg-slate-100 text-slate-700 ring-slate-200'
        : position === 3
          ? 'bg-orange-100 text-orange-800 ring-orange-200'
          : 'bg-slate-50 text-slate-500 ring-slate-100'

  return (
    <span
      className={`inline-flex h-7 w-7 items-center justify-center rounded-full text-xs font-bold ring-1 ring-inset ${highlight}`}
    >
      {position}
    </span>
  )
}

function EmptyState() {
  return (
    <div className="flex flex-col items-center justify-center px-4 py-14 text-center">
      <div className="rounded-full bg-slate-100 p-4 text-slate-400" aria-hidden="true">
        <svg className="h-8 w-8" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7">
          <path strokeLinecap="round" strokeLinejoin="round" d="M3 7h18v12H3zM3 11h18M8 15h3" />
        </svg>
      </div>
      <p className="mt-4 font-semibold text-slate-700">Aucune transaction sur cette période</p>
      <p className="mt-1 max-w-md text-sm text-slate-500">
        Seules les transactions au statut <strong>Success</strong> sont comptées. Essayez une autre
        période.
      </p>
    </div>
  )
}

export default function TopClientsTable({ clients = [] }) {
  if (clients.length === 0) {
    return <EmptyState />
  }

  return (
    <>
      {/* Desktop / tablet: horizontally scrollable table */}
      <div className="hidden overflow-x-auto sm:block">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50">
            <tr>
              <th scope="col" className="w-16 px-4 py-3 font-semibold text-slate-500">Rang</th>
              <th scope="col" className="px-4 py-3 font-semibold text-slate-500">Client</th>
              <th scope="col" className="px-4 py-3 text-right font-semibold text-slate-500">Montant total</th>
              <th scope="col" className="px-4 py-3 text-right font-semibold text-slate-500">Transactions</th>
              <th scope="col" className="px-4 py-3 font-semibold text-slate-500">Wallets</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {clients.map((client, index) => (
              <tr key={client.name} className="transition-colors hover:bg-slate-50/80">
                <td className="px-4 py-3">
                  <Rank position={index + 1} />
                </td>
                <td className="max-w-[22rem] break-words px-4 py-3 font-semibold text-slate-800">
                  {client.name}
                </td>
                <td className="whitespace-nowrap px-4 py-3 text-right font-semibold tabular-nums text-slate-900">
                  {formatAmount(client.totalAmount)}
                </td>
                <td className="px-4 py-3 text-right tabular-nums text-slate-600">
                  {formatNumber(client.transactionCount)}
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1.5">
                    {client.wallets.map((wallet) => (
                      <WalletBadge key={wallet} wallet={wallet} />
                    ))}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Mobile: stacked cards */}
      <ul className="divide-y divide-slate-100 sm:hidden">
        {clients.map((client, index) => (
          <li key={client.name} className="px-4 py-4">
            <div className="flex items-start gap-3">
              <Rank position={index + 1} />
              <div className="min-w-0 flex-1">
                <p className="break-words font-semibold text-slate-800">{client.name}</p>
                <p className="mt-1 text-lg font-bold tabular-nums text-slate-900">
                  {formatAmount(client.totalAmount)}
                </p>
                <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-2">
                  <span className="text-xs text-slate-500">
                    {formatNumber(client.transactionCount)} transaction
                    {client.transactionCount > 1 ? 's' : ''}
                  </span>
                  <div className="flex flex-wrap gap-1.5">
                    {client.wallets.map((wallet) => (
                      <WalletBadge key={wallet} wallet={wallet} />
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
