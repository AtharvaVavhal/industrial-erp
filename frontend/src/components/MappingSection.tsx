import { useState } from 'react'
import type { Option } from '../api'
import { useApi } from '../useApi'
import { Icon } from './Icon'
import { EmptyState, ErrorBanner } from './ui'

export type PartnerType = 'customer' | 'supplier'

export interface Mapping {
  type: PartnerType
  id: number
  code: string
  name: string
}

const LABEL: Record<PartnerType, string> = { customer: 'Customer', supplier: 'Supplier' }

const plural = (n: number, word: string) => `${n} ${word}${n === 1 ? '' : 's'}`

/** Edits the item's mapping list in local state only; the item form persists it on Save. */
export function MappingSection({ rows, readOnly, warning, onChange, onPendingChange }: {
  rows: Mapping[]
  readOnly: boolean
  /** Why the form refused to save, if it was because of this section. */
  warning: string
  onChange: (rows: Mapping[]) => void
  /** Names the partner that is selected but not in the list, or '' when there is none. */
  onPendingChange: (label: string) => void
}) {
  const [type, setType] = useState<PartnerType>('supplier')
  // One selected id drives both dropdowns, so code and name cannot drift apart.
  const [selected, setSelected] = useState('')
  const [message, setMessage] = useState('')
  const { data: options, error, loading } = useApi<Option[]>(readOnly ? null : `/${type}s/options`)

  function choose(next: string) {
    setSelected(next)
    setMessage('')
    const option = options?.find((o) => String(o.id) === next)
    const unadded = option && !rows.some((r) => r.type === type && r.id === option.id)
    onPendingChange(unadded ? `${LABEL[type]} ${option.code}` : '')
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

  const count = (t: PartnerType) => rows.filter((r) => r.type === t).length

  return (
    <section className="panel overflow-hidden">
      <div className="panel-header">
        <div>
          <h2 className="panel-title">Select Type &amp; Add Supplier/Customer to List</h2>
          <p className="panel-note">
            {readOnly ? 'Suppliers and customers linked to this item.' : 'Changes are stored only when you save the item.'}
          </p>
        </div>
        <p className="panel-note tabular-nums" data-testid="mapping-count">
          <span className="font-semibold text-ink">{plural(rows.length, 'mapping')}</span>
          {' · '}{plural(count('supplier'), 'supplier')}, {plural(count('customer'), 'customer')}
        </p>
      </div>
      {!readOnly && (
        // Enter here means Add. Left alone, it would submit the item form without the mapping.
        <div className="space-y-3 border-b border-line p-4"
          onKeyDown={(e) => {
            if (e.key !== 'Enter' || e.target instanceof HTMLButtonElement) return
            e.preventDefault()
            add()
          }}>
          <fieldset className="inline-flex gap-1 rounded-lg border border-line bg-canvas p-1">
            <legend className="sr-only">Mapping type</legend>
            {(['supplier', 'customer'] as const).map((t) => (
              <label key={t}
                className="relative flex h-8 items-center gap-2 rounded-md px-4 text-[13px] font-medium text-muted has-checked:bg-surface has-checked:text-brand-hover has-checked:shadow-xs has-focus-visible:outline-2 has-focus-visible:outline-brand">
                {/* Transparent but full size, so it stays clickable and keyboard operable. */}
                <input type="radio" name="partnerType" className="absolute inset-0 cursor-pointer opacity-0"
                  checked={type === t} onChange={() => { setType(t); choose('') }} />
                <Icon name={`${t}s`} />
                Is {LABEL[t]}
              </label>
            ))}
          </fieldset>
          <div className="grid items-end gap-3 md:grid-cols-[minmax(0,1fr)_minmax(0,1.6fr)_auto]">
            <label className="label mb-0">
              Select Code
              <select className="input mt-1 font-normal" value={selected} onChange={(e) => choose(e.target.value)}>
                <option value="">{loading ? 'Loading…' : 'Select Code'}</option>
                {options?.map((o) => <option key={o.id} value={o.id}>{o.code}</option>)}
              </select>
            </label>
            <label className="label mb-0">
              Select Name
              <select className="input mt-1 font-normal" value={selected} onChange={(e) => choose(e.target.value)}>
                <option value="">{loading ? 'Loading…' : 'Select Name'}</option>
                {options?.map((o) => <option key={o.id} value={o.id}>{o.name} ({o.code})</option>)}
              </select>
            </label>
            <button type="button" id="mapping-add" className="btn btn-primary" onClick={add}
              disabled={!options?.some((o) => String(o.id) === selected)}>Add</button>
          </div>
          <ErrorBanner message={message || warning || error} />
          {options?.length === 0 && (
            <p className="panel-note">No {type}s yet. Create one in {LABEL[type]} Master first.</p>
          )}
        </div>
      )}
      <div className="overflow-x-auto">
        <table className="w-full" aria-label="Mappings">
          <thead>
            <tr>
              <th className="th w-16 pl-4">S.No</th>
              <th className="th w-32">Type</th>
              <th className="th">Code</th>
              <th className="th">Name</th>
              {!readOnly && <th className="th w-24 pr-4 text-right">Action</th>}
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr>
                <td className="td" colSpan={readOnly ? 4 : 5}>
                  <EmptyState icon="link" title="No mappings added yet.">
                    {!readOnly && <p className="panel-note">Pick a code or name above, then select Add.</p>}
                  </EmptyState>
                </td>
              </tr>
            )}
            {rows.map((row, index) => (
              <tr key={`${row.type}-${row.id}`} className="tr">
                <td className="td pl-4 text-muted tabular-nums">{index + 1}</td>
                <td className="td">
                  <span className={`badge ${row.type === 'customer' ? 'bg-brand-soft text-brand-hover' : 'bg-amber-50 text-amber-800'}`}>
                    {LABEL[row.type]}
                  </span>
                </td>
                <td className="td font-medium">{row.code}</td>
                <td className="td">{row.name}</td>
                {!readOnly && (
                  <td className="td pr-3 text-right">
                    <button type="button" className="btn-row btn-row-danger" aria-label={`Delete ${row.code}`}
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
    </section>
  )
}
