import { Link } from 'react-router-dom'
import type { DashboardSummary } from '../api'
import { ErrorBanner } from '../components/ui'
import { masters } from '../masters'
import { useApi } from '../useApi'

export function Dashboard() {
  const { data, error } = useApi<DashboardSummary>('/dashboard/summary')
  const counts = [
    ['Total Items', data?.items],
    ['Total Customers', data?.customers],
    ['Total Suppliers', data?.suppliers],
    ['Customer Mappings', data?.customerMappings],
    ['Supplier Mappings', data?.supplierMappings],
  ] as const

  return (
    <div className="space-y-4">
      <ErrorBanner message={error} />
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        {counts.map(([label, value]) => (
          <div key={label} className="panel border-t-2 border-t-sky-600 p-4">
            <p className="text-xs font-semibold text-slate-500 uppercase">{label}</p>
            <p className="mt-1 text-2xl font-semibold" data-testid={label}>{value ?? (error ? '—' : '…')}</p>
          </div>
        ))}
      </div>
      <section className="panel">
        <h2 className="panel-title">Quick Actions</h2>
        <div className="flex flex-wrap gap-2 p-4">
          {masters.map((m) => (
            <Link key={m.route} className="btn btn-primary" to={`/${m.route}/new`}>+ New {m.singular}</Link>
          ))}
        </div>
      </section>
      <section className="panel overflow-x-auto">
        <h2 className="panel-title">Recent Items</h2>
        <table className="w-full">
          <thead>
            <tr><th className="th">Item Code</th><th className="th">Item Name</th><th className="th">Entered</th></tr>
          </thead>
          <tbody>
            {data?.recentItems.length === 0 && (
              <tr><td className="td text-center text-slate-500" colSpan={3}>No items yet.</td></tr>
            )}
            {data?.recentItems.map((item) => (
              <tr key={item.id}>
                <td className="td"><Link className="text-sky-700 hover:underline" to={`/items/${item.id}`}>{item.itemCode}</Link></td>
                <td className="td">{item.itemName}</td>
                <td className="td">{new Date(item.systemEntryDate).toLocaleString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </div>
  )
}
