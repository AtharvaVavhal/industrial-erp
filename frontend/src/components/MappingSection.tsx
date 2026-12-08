import { useState } from 'react'
import type { Option } from '../api'
import { useApi } from '../useApi'
import { ErrorBanner } from './ui'

export type PartnerType = 'customer' | 'supplier'

export interface Mapping {
  type: PartnerType
  id: number
  code: string
  name: string
}

const LABEL: Record<PartnerType, string> = { customer: 'Customer', supplier: 'Supplier' }

/** Edits the item's mapping list in local state only; the item form persists it on Save. */
export function MappingSection({ rows, readOnly, onChange }: {
  rows: Mapping[]
  readOnly: boolean
  onChange: (rows: Mapping[]) => void
}) {
  const [type, setType] = useState<PartnerType>('supplier')
  // One selected id drives both dropdowns, so code and name cannot drift apart.
  const [selected, setSelected] = useState('')
  const [message, setMessage] = useState('')
  const { data: options, error } = useApi<Option[]>(readOnly ? null : `/${type}s/options`)

  function choose(next: string) {
    setSelected(next)
    setMessage('')
  }

  function add() {
    const option = options?.find((o) => String(o.id) === selected)
    if (!option) return
    if (rows.some((r) => r.type === type && r.id === option.id)) {
      setMessage(`${LABEL[type]} ${option.code} is already in the list.`)
    } else {
      onChange([...rows, { type, id: option.id, code: option.code, name: option.name }])
      choose('')
    }
  }

  return (
    <section className="panel">
      <h2 className="panel-title">Select Type &amp; Add Supplier/Customer to List</h2>
      <div className="space-y-4 p-5">
        {!readOnly && (
          <>
            <div className="flex gap-8 text-sm font-medium">
              {(['supplier', 'customer'] as const).map((t) => (
                <label key={t} className="flex cursor-pointer items-center gap-2">
                  <input type="radio" name="partnerType" checked={type === t}
                    onChange={() => { setType(t); choose('') }} />
                  Is {LABEL[t]}
                </label>
              ))}
            </div>
            <div className="grid items-end gap-3 md:grid-cols-[1fr_1fr_auto]">
              <label className="text-xs font-medium text-slate-600">
                Select Code
                <select className="input mt-1 font-normal" value={selected} onChange={(e) => choose(e.target.value)}>
                  <option value="">Select Code</option>
                  {options?.map((o) => <option key={o.id} value={o.id}>{o.code}</option>)}
                </select>
              </label>
              <label className="text-xs font-medium text-slate-600">
                Select Name
                <select className="input mt-1 font-normal" value={selected} onChange={(e) => choose(e.target.value)}>
                  <option value="">Select Name</option>
                  {options?.map((o) => <option key={o.id} value={o.id}>{o.name} ({o.code})</option>)}
                </select>
              </label>
              <button type="button" className="btn btn-primary px-6" onClick={add}
                disabled={!options?.some((o) => String(o.id) === selected)}>Add</button>
            </div>
            <ErrorBanner message={message || error} />
            {options?.length === 0 && (
              <p className="text-sm text-slate-500">No {type}s yet. Create one in {LABEL[type]} Master first.</p>
            )}
          </>
        )}
        <div className="overflow-x-auto">
          <table className="w-full border border-slate-200" aria-label="Mappings">
            <thead>
              <tr>
                <th className="th w-14">S.No</th>
                <th className="th">Type</th>
                <th className="th">Code</th>
                <th className="th">Name</th>
                {!readOnly && <th className="th w-24">Action</th>}
              </tr>
            </thead>
            <tbody>
              {rows.length === 0 && (
                <tr>
                  <td className="td text-center text-slate-500" colSpan={readOnly ? 4 : 5}>No entries added yet.</td>
                </tr>
              )}
              {rows.map((row, index) => (
                <tr key={`${row.type}-${row.id}`} className="tr">
                  <td className="td">{index + 1}</td>
                  <td className="td">{LABEL[row.type]}</td>
                  <td className="td">{row.code}</td>
                  <td className="td">{row.name}</td>
                  {!readOnly && (
                    <td className="td">
                      <button type="button" className="btn-row btn-row-danger"
                        aria-label={`Remove ${row.code}`}
                        onClick={() => { onChange(rows.filter((r) => r !== row)); setMessage('') }}>
                        Delete
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  )
}
