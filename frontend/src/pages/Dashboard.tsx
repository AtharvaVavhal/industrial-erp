import { Link } from 'react-router-dom'
import type { DashboardSummary } from '../api'
import { useAuth } from '../auth'
import { Icon } from '../components/Icon'
import { EmptyState, ErrorBanner, Loading } from '../components/ui'
import { masters } from '../masters'
import { useApi } from '../useApi'

export function Dashboard() {
  const { canEdit } = useAuth()
  const { data, error, loading } = useApi<DashboardSummary>('/dashboard/summary')
  const metrics = [
    { label: 'Total Items', value: data?.items, icon: 'items', to: '/items' },
    { label: 'Total Customers', value: data?.customers, icon: 'customers', to: '/customers' },
    { label: 'Total Suppliers', value: data?.suppliers, icon: 'suppliers', to: '/suppliers' },
    // Mappings are managed inside each item.
    { label: 'Customer Mappings', value: data?.customerMappings, icon: 'link', to: '/items' },
    { label: 'Supplier Mappings', value: data?.supplierMappings, icon: 'link', to: '/items' },
  ] as const

  return (
    <div className="space-y-4">
      <ErrorBanner message={error} />
      <div className="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-5">
        {metrics.map((m) => (
          <Link key={m.label} to={m.to} className="panel p-4 transition-colors hover:border-brand/50">
            <span className="flex items-center justify-between gap-2 text-[13px] font-medium text-muted">
              {m.label}
              <Icon name={m.icon} className="size-[18px] text-brand" />
            </span>
            <span className="mt-3 block text-[32px] leading-9 font-semibold tracking-tight text-midnight tabular-nums"
              data-testid={m.label}>
              {m.value ?? (error ? '—' : '…')}
            </span>
          </Link>
        ))}
      </div>
      {canEdit && (
        <section className="panel flex flex-wrap items-center justify-between gap-3 px-4 py-3">
          <h2 className="panel-title">Quick actions</h2>
          <div className="flex flex-wrap gap-2">
            {masters.map((m) => (
              <Link key={m.route} className="btn btn-sm" to={`/${m.route}/new`}>+ New {m.singular}</Link>
            ))}
          </div>
        </section>
      )}
      <section className="panel overflow-hidden">
        <div className="panel-header">
          <h2 className="panel-title">Recent items</h2>
          <Link className="text-[13px] font-medium text-brand-hover hover:underline" to="/items">View all</Link>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead>
              <tr><th className="th px-4">Item Code</th><th className="th">Item Name</th><th className="th px-4 text-right">Entered</th></tr>
            </thead>
            <tbody>
              {loading && <tr><td className="td py-6 text-center" colSpan={3}><Loading /></td></tr>}
              {data?.recentItems.length === 0 && (
                <tr><td className="td" colSpan={3}><EmptyState icon="items" title="No items yet." /></td></tr>
              )}
              {data?.recentItems.map((item) => (
                <tr key={item.id} className="tr">
                  <td className="td px-4"><Link className="font-medium text-brand-hover hover:underline" to={`/items/${item.id}`}>{item.itemCode}</Link></td>
                  <td className="td">{item.itemName}</td>
                  <td className="td px-4 text-right text-muted tabular-nums">{new Date(item.systemEntryDate).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  )
}
