import { useState } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router-dom'
import { api, type MasterRecord, type Page } from '../api'
import { ConfirmDelete, ErrorBanner } from '../components/ui'
import type { Master } from '../masters'
import { useApi } from '../useApi'

const SIZE = 10

export function MasterList({ master }: { master: Master }) {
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

  function go(nextQ: string, nextPage: number) {
    const next: Record<string, string> = {}
    if (nextQ) next.q = nextQ
    if (nextPage) next.page = String(nextPage)
    setParams(next, { replace: true })
  }

  async function remove() {
    if (!doomed) return
    setBusy(true)
    try {
      await api(`/${master.route}/${doomed.id}`, 'DELETE')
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
      {notice && <div className="rounded border border-green-300 bg-green-50 px-3 py-2 text-sm text-green-800">{notice}</div>}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <input
          type="search"
          className="input max-w-xs"
          aria-label="Search"
          placeholder="Search by code or name"
          value={q}
          onChange={(e) => go(e.target.value, 0)}
        />
        <Link className="btn btn-primary" to={`/${master.route}/new`}>+ Add {master.singular}</Link>
      </div>
      <ErrorBanner message={error} />
      <div className="panel overflow-x-auto">
        <table className="w-full">
          <thead>
            <tr>
              {master.columns.map((c) => <th key={c.name} className="th">{c.label}</th>)}
              <th className="th w-44">Actions</th>
            </tr>
          </thead>
          <tbody>
            {(loading || data?.content.length === 0) && (
              <tr>
                <td className="td py-6 text-center text-slate-500" colSpan={master.columns.length + 1}>
                  {loading ? 'Loading…' : q ? 'No records match your search.' : 'No records yet.'}
                </td>
              </tr>
            )}
            {data?.content.map((record) => (
              <tr key={record.id} className="hover:bg-sky-50">
                {master.columns.map((c) => <td key={c.name} className="td">{record[c.name] ?? '—'}</td>)}
                <td className="td whitespace-nowrap">
                  <Link className="mr-3 text-sky-700 hover:underline" to={`/${master.route}/${record.id}`}>View</Link>
                  <Link className="mr-3 text-sky-700 hover:underline" to={`/${master.route}/${record.id}/edit`}>Edit</Link>
                  <button type="button" className="cursor-pointer text-red-700 hover:underline"
                    onClick={() => { setDeleteError(''); setDoomed(record) }}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {data && (
        <div className="flex items-center justify-between text-sm text-slate-600">
          <span>{data.totalElements} record(s)</span>
          <div className="flex items-center gap-2">
            <button type="button" className="btn" disabled={page === 0} onClick={() => go(q, page - 1)}>Previous</button>
            <span>Page {data.totalPages === 0 ? 0 : page + 1} of {data.totalPages}</span>
            <button type="button" className="btn" disabled={page + 1 >= data.totalPages}
              onClick={() => go(q, page + 1)}>Next</button>
          </div>
        </div>
      )}
      {doomed && (
        <ConfirmDelete
          what={`${master.singular.toLowerCase()} ${doomed[master.codeField]}`}
          error={deleteError}
          busy={busy}
          onConfirm={() => void remove()}
          onCancel={() => setDoomed(null)}
        />
      )}
    </div>
  )
}
