import { useEffect, useState } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router-dom'
import { api, type MasterRecord, type Page } from '../api'
import { Icon } from '../components/Icon'
import { useAuth } from '../auth'
import { ConfirmDelete, EmptyState, ErrorBanner, Loading } from '../components/ui'
import type { Master } from '../masters'
import { useApi } from '../useApi'

const SIZE = 10

export function MasterList({ master }: { master: Master }) {
  const { canEdit } = useAuth()
  const [params, setParams] = useSearchParams()
  const notice = (useLocation().state as { notice?: string } | null)?.notice
  const q = params.get('q') ?? ''
  const page = Math.max(Number(params.get('page')) || 0, 0)
  const { data, error, loading, reload } = useApi<Page<MasterRecord>>(
    `/${master.route}?q=${encodeURIComponent(q)}&page=${page}&size=${SIZE}`,
  )
  const [doomed, setDoomed] = useState<MasterRecord | null>(null)
  const [deleteError, setDeleteError] = useState('')
  const [busy, setBusy] = useState(false)
  const [deleted, setDeleted] = useState('')
  const banner = deleted || notice
  // List rows carry no mappings, so an item is fetched to say what deleting it would remove.
  const linked = useApi<MasterRecord>(master.route === 'items' && doomed ? `/items/${doomed.id}` : null)

  function go(nextQ: string, nextPage: number) {
    const next: Record<string, string> = {}
    if (nextQ) next.q = nextQ
    if (nextPage) next.page = String(nextPage)
    setParams(next, { replace: true })
  }

  const last = data && data.totalPages > 0 ? data.totalPages - 1 : undefined
  useEffect(() => {
    if (last === undefined || page <= last) return
    setParams((current) => {
      current.set('page', String(last))
      return current
    }, { replace: true })
  }, [last, page, setParams])

  function mappingWarning() {
    if (linked.loading) return 'Checking its mappings…'
    if (linked.error) return 'Any supplier and customer mappings of this item will also be removed.'
    const suppliers = linked.data?.suppliers?.length ?? 0
    const customers = linked.data?.customers?.length ?? 0
    if (!suppliers && !customers) return ''
    return `Its mappings will also be removed: ${suppliers} supplier(s), ${customers} customer(s).`
  }

  async function remove() {
    if (!doomed) return
    setBusy(true)
    try {
      await api(`/${master.route}/${doomed.id}`, 'DELETE')
      setDeleted(`${master.singular} ${doomed[master.codeField]} deleted.`)
      setDoomed(null)
      // Step back if the last row on this page was removed.
      if (data?.content.length === 1 && page > 0) go(q, page - 1)
      else reload()
    } catch (e) {
      setDeleteError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-3">
      {banner && (
        <div role="status" className="flex items-center gap-2 rounded-md border border-success/30 bg-green-50 px-3 py-2 text-[13px] text-green-800">
          <Icon name="check" className="size-4 text-success" />
          {banner}
        </div>
      )}
      <ErrorBanner message={error} />
      <div className="panel overflow-hidden">
        <div className="panel-header">
          <div className="relative w-full max-w-sm">
            <Icon name="search" className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted" />
            <input
              type="search"
              className="input pl-9"
              aria-label="Search"
              placeholder="Search by code or name"
              value={q}
              onChange={(e) => go(e.target.value, 0)}
            />
          </div>
          {data && <span className="panel-note tabular-nums">{data.totalElements} record(s)</span>}
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead>
              <tr>
                {master.columns.map((c) => <th key={c.name} className="th first:pl-4">{c.label}</th>)}
                <th className="th pr-4 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {(loading || error || data?.content.length === 0) && (
                <tr>
                  <td className="td py-4 text-center" colSpan={master.columns.length + 1}>
                    {loading ? <Loading /> : error ? (
                      <EmptyState icon="alert" title="Could not load the list.">
                        <button type="button" className="btn btn-sm" onClick={reload}>Try again</button>
                      </EmptyState>
                    ) : q ? (
                      <EmptyState icon="search" title="No records match your search.">
                        <button type="button" className="btn btn-sm" onClick={() => go('', 0)}>Clear search</button>
                      </EmptyState>
                    ) : (
                      <EmptyState icon={master.route} title="No records yet.">
                        {canEdit && <p className="panel-note">Use “Add {master.singular}” to create the first one.</p>}
                      </EmptyState>
                    )}
                  </td>
                </tr>
              )}
              {data?.content.map((record) => (
                <tr key={record.id} className="tr">
                  {master.columns.map((c) => (
                    <td key={c.name}
                      className={`td first:pl-4 first:font-medium ${typeof record[c.name] === 'number' || c.name === 'sellingPrice' ? 'tabular-nums' : ''}`}>
                      {c.name === master.codeField
                        ? <span className="block max-w-56 truncate" title={String(record[c.name])}>{record[c.name]}</span>
                        : c.name === master.nameField
                          ? <span className="block min-w-40 wrap-anywhere">{record[c.name]}</span>
                          : <span className="wrap-break-word">{record[c.name] ?? <span className="text-muted">—</span>}</span>}
                    </td>
                  ))}
                  <td className="td pr-3 text-right whitespace-nowrap">
                    <Link className="btn-row" to={`/${master.route}/${record.id}`}>View</Link>
                    {canEdit && (
                      <>
                        <Link className="btn-row" to={`/${master.route}/${record.id}/edit`}>Edit</Link>
                        <button type="button" className="btn-row btn-row-danger"
                          onClick={() => { setDeleteError(''); setDoomed(record) }}>Delete</button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {data && data.totalPages > 0 && (
          <div className="flex items-center justify-end gap-3 border-t border-line px-4 py-2">
            <span className="panel-note tabular-nums">Page {page + 1} of {data.totalPages}</span>
            <button type="button" className="btn btn-sm" disabled={page === 0} onClick={() => go(q, page - 1)}>Previous</button>
            <button type="button" className="btn btn-sm" disabled={page + 1 >= data.totalPages}
              onClick={() => go(q, page + 1)}>Next</button>
          </div>
        )}
      </div>
      {doomed && (
        <ConfirmDelete
          what={`${master.singular.toLowerCase()} ${doomed[master.codeField]}`}
          error={deleteError}
          warning={mappingWarning()}
          busy={busy || linked.loading}
          onConfirm={() => void remove()}
          onCancel={() => setDoomed(null)}
        />
      )}
    </div>
  )
}
