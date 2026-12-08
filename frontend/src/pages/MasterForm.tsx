import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { Link, useBlocker, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError, type MasterRecord } from '../api'
import { LookupSelect } from '../components/LookupSelect'
import { MappingSection, type Mapping } from '../components/MappingSection'
import { ConfirmDiscard, ErrorBanner } from '../components/ui'
import type { Field, Master } from '../masters'
import { useApi } from '../useApi'

type Values = Record<string, string>

/** Loads the record (if any) before mounting the form, so form state starts from real data. */
export function MasterForm({ master, mode }: { master: Master; mode: 'new' | 'view' | 'edit' }) {
  const { id } = useParams()
  const { data, error, loading } = useApi<MasterRecord>(mode === 'new' ? null : `/${master.route}/${id}`)

  if (loading) return <p className="text-sm text-slate-500">Loading…</p>
  if (error) {
    return (
      <div className="space-y-3">
        <ErrorBanner message={error} />
        <Link className="btn" to={`/${master.route}`}>Back to list</Link>
      </div>
    )
  }
  return <Form key={`${mode}-${id}`} master={master} mode={mode} record={data} />
}

function initialValues(master: Master, record?: MasterRecord): Values {
  const fields = master.sections.flatMap((s) => s.fields)
  return Object.fromEntries(
    fields.map((f) => [f.name, record ? String(record[f.name] ?? '') : (f.initial ?? '')]),
  )
}

function initialMappings(record?: MasterRecord): Mapping[] {
  return [
    ...(record?.customers ?? []).map((p) => ({ type: 'customer' as const, id: p.id, code: p.code, name: p.name })),
    ...(record?.suppliers ?? []).map((p) => ({ type: 'supplier' as const, id: p.id, code: p.code, name: p.name })),
  ]
}

/** Order-independent, so removing and re-adding the same partner is not a change. */
const snapshot = (values: Values, mappings: Mapping[]) =>
  JSON.stringify([values, mappings.map((m) => `${m.type}-${m.id}`).sort()])

function validate(field: Field, value: string): string | undefined {
  const v = value.trim()
  if (!v) return field.required ? `${field.label} is required.` : undefined
  if (field.kind === 'decimal') {
    if (!/^\d{1,18}(\.\d{1,2})?$/.test(v)) return 'Enter a positive number with up to 2 decimals.'
    if (field.max !== undefined && Number(v) > field.max) return `Must be at most ${field.max}.`
  }
  if (field.kind === 'email' && !/^[^\s@]+@[^\s@]+$/.test(v)) return 'Enter a valid email address.'
  if (field.digits && !new RegExp(`^\\d{1,${field.digits}}$`).test(v)) return `Digits only, up to ${field.digits}.`
  return undefined
}

function Form({ master, mode, record }: { master: Master; mode: 'new' | 'view' | 'edit'; record?: MasterRecord }) {
  const navigate = useNavigate()
  const readOnly = mode === 'view'
  const isItem = master.route === 'items'
  const fields = master.sections.flatMap((s) => s.fields)
  const [values, setValues] = useState(() => initialValues(master, record))
  const [mappings, setMappings] = useState(() => initialMappings(record))
  const [errors, setErrors] = useState<Values>({})
  const [saveError, setSaveError] = useState('')
  const [saving, setSaving] = useState(false)
  const [resetCount, setResetCount] = useState(0)

  const dirty = !readOnly
    && snapshot(values, mappings) !== snapshot(initialValues(master, record), initialMappings(record))
  const saved = useRef(false)
  const blocker = useBlocker(({ currentLocation, nextLocation }) =>
    dirty && !saved.current && currentLocation.pathname !== nextLocation.pathname)

  // Refresh and tab close are handled by the browser's own prompt.
  useEffect(() => {
    if (!dirty) return
    const warn = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty])

  function set(name: string, value: string) {
    setValues((current) => {
      const next = { ...current, [name]: value }
      // A new parent invalidates the whole chain of children.
      const clearChildren = (parent: string) =>
        fields.filter((f) => f.parent === parent).forEach((f) => {
          next[f.name] = ''
          clearChildren(f.name)
        })
      if (value !== current[name]) clearChildren(name)
      return next
    })
    setErrors((current) => ({ ...current, [name]: '' }))
  }

  function clear() {
    setValues(initialValues(master, record))
    setMappings(initialMappings(record))
    setErrors({})
    setSaveError('')
    setResetCount((n) => n + 1)
  }

  function payload() {
    const body: Record<string, unknown> = {}
    for (const f of fields) {
      const v = values[f.name].trim()
      body[f.name] = v === '' ? null : f.kind === 'lookup' ? Number(v) : v
    }
    // Text columns are written by the server from the chosen lookup. Only carry over
    // text that never had a lookup id, so it is not lost on update.
    for (const [textColumn, idColumn] of Object.entries(master.derived)) {
      if (record && !record[idColumn] && !body[idColumn]) body[textColumn] = record[textColumn]
    }
    if (isItem) {
      body.customerIds = mappings.filter((m) => m.type === 'customer').map((m) => m.id)
      body.supplierIds = mappings.filter((m) => m.type === 'supplier').map((m) => m.id)
    }
    return body
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault()
    const found: Values = {}
    for (const f of fields) {
      const message = validate(f, values[f.name])
      if (message) found[f.name] = message
    }
    setErrors(found)
    if (Object.keys(found).length > 0) {
      setSaveError('Please correct the highlighted fields.')
      return
    }
    setSaving(true)
    setSaveError('')
    try {
      await api(
        record ? `/${master.route}/${record.id}` : `/${master.route}`,
        record ? 'PUT' : 'POST',
        payload(),
      )
      saved.current = true
      navigate(`/${master.route}`, {
        state: { notice: `${master.singular} ${values[master.codeField].trim()} saved.` },
      })
    } catch (e) {
      setSaveError((e as Error).message)
      if (e instanceof ApiError) setErrors(e.fields)
      setSaving(false)
      window.scrollTo({ top: 0 })
    }
  }

  function control(f: Field) {
    const common = {
      id: f.name,
      className: `input ${errors[f.name] ? 'border-red-500' : ''}`,
      value: values[f.name],
      disabled: readOnly,
      maxLength: f.maxLength,
    }
    if (f.kind === 'lookup') {
      return (
        <LookupSelect
          key={resetCount}
          id={f.name}
          type={f.lookup!}
          label={f.label}
          value={values[f.name]}
          parentId={f.parent ? values[f.parent] : undefined}
          needsParent={!!f.parent}
          readOnly={readOnly}
          onChange={(v) => set(f.name, v)}
        />
      )
    }
    if (f.kind === 'textarea') {
      return <textarea {...common} rows={2} onChange={(e) => set(f.name, e.target.value)} />
    }
    return (
      <input {...common} inputMode={f.kind === 'decimal' ? 'decimal' : undefined}
        onChange={(e) => set(f.name, e.target.value)} />
    )
  }

  // Legacy text with no lookup id would otherwise be invisible.
  const unlinked = Object.entries(master.derived).filter(([t, i]) => record?.[t] && !record[i])
  const heading = mode === 'new' ? `New ${master.singular}` : `${mode === 'edit' ? 'Edit' : 'View'} ${master.singular}`

  return (
    <form onSubmit={(e) => void submit(e)} noValidate className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-lg font-semibold">{heading}</h2>
        {record?.systemEntryDate && (
          <span className="text-xs text-slate-500">
            Entered {new Date(String(record.systemEntryDate)).toLocaleString()}
          </span>
        )}
      </div>
      <ErrorBanner message={saveError} />
      {master.sections.map((section) => (
        <section key={section.title} className="panel">
          <h3 className="panel-title">{section.title}</h3>
          <div className="grid gap-x-4 gap-y-3 p-4 md:grid-cols-2 xl:grid-cols-3">
            {section.fields.map((f) => (
              <div key={f.name} className={f.kind === 'textarea' ? 'md:col-span-2 xl:col-span-3' : ''}>
                <label htmlFor={f.name} className="mb-1 block text-xs font-semibold text-slate-600">
                  {f.label}{f.required && <span className="text-red-600"> *</span>}
                </label>
                {control(f)}
                {errors[f.name] && <p className="mt-1 text-xs text-red-700">{errors[f.name]}</p>}
              </div>
            ))}
          </div>
        </section>
      ))}
      {unlinked.length > 0 && (
        <p className="text-xs text-slate-500">
          Stored text without a linked value: {unlinked.map(([t]) => `${t}: ${record![t]}`).join(', ')}
        </p>
      )}
      {isItem && <MappingSection key={resetCount} rows={mappings} readOnly={readOnly} onChange={setMappings} />}
      <div className="sticky bottom-0 flex justify-end gap-2 border-t border-slate-200 bg-slate-100 py-2">
        {readOnly ? (
          <>
            <Link className="btn" to={`/${master.route}`}>Back to list</Link>
            {/* A distinct key stops React reusing this node as the submit button. */}
            <Link key="edit" className="btn btn-primary" to={`/${master.route}/${record!.id}/edit`}>Edit</Link>
          </>
        ) : (
          <>
            <Link className="btn" to={`/${master.route}`}>Cancel</Link>
            <button type="button" className="btn" onClick={clear}>Clear</button>
            <button type="submit" className="btn btn-primary px-6" disabled={saving}>
              {saving ? 'Saving…' : 'Save'}
            </button>
          </>
        )}
      </div>
      {blocker.state === 'blocked' && (
        <ConfirmDiscard onDiscard={() => blocker.proceed()} onKeep={() => blocker.reset()} />
      )}
    </form>
  )
}
