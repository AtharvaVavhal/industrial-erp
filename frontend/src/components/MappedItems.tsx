import { useState } from 'react'
import { Link } from 'react-router-dom'
import type { Page } from '../api'
import { useApi } from '../useApi'
import { EmptyState, ErrorBanner, Loading } from './ui'

interface MappedItem {
  id: number
  itemId: number
  itemCode: string
  itemName: string
}

const SIZE = 10

/** Read-only list of the items a customer or supplier is mapped to. Mappings are edited on the item. */
export function MappedItems({ partner, partnerId }: { partner: 'customer' | 'supplier'; partnerId: number }) {
  const [page, setPage] = useState(0)
  const { data, error, loading } = useApi<Page<MappedItem>>(
    `/mappings/${partner}s?${partner}Id=${partnerId}&page=${page}&size=${SIZE}`,
  )

  return (
    <section className="panel overflow-hidden">
      <div className="panel-header">
        <div>
          <h2 className="panel-title">Mapped Items</h2>
          <p className="panel-note">To remove a mapping, edit the item.</p>
        </div>
        {data && <span className="panel-note tabular-nums">{data.totalElements} item(s)</span>}
      </div>
      {error && <div className="p-4"><ErrorBanner message={error} /></div>}
      {loading && <div className="p-4"><Loading /></div>}
      {data?.totalElements === 0 && <EmptyState icon="link" title="Not mapped to any item." />}
      {!!data?.content.length && (
        <div className="overflow-x-auto">
          <table className="w-full" aria-label="Mapped items">
            <thead>
              <tr>
                <th className="th pl-4">Item Code</th>
                <th className="th">Item Name</th>
                <th className="th w-24 pr-4 text-right">Action</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((m) => (
                <tr key={m.id} className="tr">
                  <td className="td pl-4 font-medium">{m.itemCode}</td>
                  <td className="td">{m.itemName}</td>
                  <td className="td pr-3 text-right">
                    <Link className="btn-row" to={`/items/${m.itemId}`}>View</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && data.totalPages > 1 && (
        <div className="flex items-center justify-end gap-2 border-t border-line px-4 py-2">
          <button type="button" className="btn btn-sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span className="panel-note tabular-nums">Page {page + 1} of {data.totalPages}</span>
          <button type="button" className="btn btn-sm" disabled={page + 1 >= data.totalPages}
            onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </section>
  )
}
