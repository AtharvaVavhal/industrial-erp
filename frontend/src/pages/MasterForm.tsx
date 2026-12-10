import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { Link, useBlocker, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError, type MasterRecord } from '../api'
import { useAuth } from '../auth'
import { LookupSelect } from '../components/LookupSelect'
import { MappedItems } from '../components/MappedItems'
import { MappingSection, type Mapping } from '../components/MappingSection'
import { ConfirmDiscard, ErrorBanner, Loading } from '../components/ui'
import type { Field, Master } from '../masters'
import { useApi } from '../useApi'
import { clean, EMAIL } from '../validation'

type Values = Record<string, string>

const MAPPINGS = 'Supplier and Customer Mappings'
const MAPPED = 'Mapped Items'
const sectionId = (title: string) => `section-${title.toLowerCase().replaceAll(' ', '-')}`

/** Stays in view while scrolling, so any part of a long record is one click away. */
function SectionNav({ titles }: { titles: string[] }) {
  return (
    <nav aria-label="Form sections" className="sticky top-0 z-10 -mx-1 flex gap-1 overflow-x-auto bg-canvas px-1 py-2">
      {titles.map((title) => (
        <button key={title} type="button" className="btn btn-sm shrink-0"
          onClick={() => document.getElementById(sectionId(title))?.scrollIntoView({ block: 'start' })}>
          {title}
        </button>
      ))}
    </nav>
  )
}

/** Loads the record (if any) before mounting the form, so form state starts from real data. */
export function MasterForm({ master, mode }: { master: Master; mode: 'new' | 'view' | 'edit' }) {
  const { id } = useParams()
  const { data, error, loading } = useApi<MasterRecord>(mode === 'new' ? null : `/${master.route}/${id}`)

  if (loading) return <Loading />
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
  const v = clean(value)
  if (!v) return field.required ? `${field.label} is required.` : undefined
  if (field.kind === 'decimal') {
    if (!/^\d{1,18}(\.\d{1,2})?$/.test(v)) return 'Enter a positive number with up to 2 decimals.'
    if (field.max !== undefined && Number(v) > field.max) return `Must be at most ${field.max}.`
  }
  if (field.kind === 'email' && !EMAIL.test(v)) return 'Enter a valid email address.'
  if (field.digits && !new RegExp(`^\\d{1,${field.digits}}$`).test(v)) return `Digits only, up to ${field.digits}.`
  return undefined
}

function Form({ master, mode, record }: { master: Master; mode: 'new' | 'view' | 'edit'; record?: MasterRecord }) {
  const navigate = useNavigate()
  const { canEdit } = useAuth()
  const readOnly = mode === 'view'
  const isItem = master.route === 'items'
  const fields = master.sections.flatMap((s) => s.fields)
  const [values, setValues] = useState(() => initialValues(master, record))
  const [mappings, setMappings] = useState(() => initialMappings(record))
  const [errors, setErrors] = useState<Values>({})
  const [saveError, setSaveError] = useState('')
  const [saving, setSaving] = useState(false)
  const [pendingPartner, setPendingPartner] = useState('')
  const [mappingWarning, setMappingWarning] = useState('')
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
    setPendingPartner('')
    setMappingWarning('')
    setResetCount((n) => n + 1)
  }

  function payload() {
    const body: Record<string, unknown> = {}
    for (const f of fields) {
      const v = clean(values[f.name])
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
    // The server refuses the update if someone else has saved since this record was loaded.
    if (record) body.version = record.version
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
      // Bring the first problem into view; Save is usually pressed from the bottom of a long form.
      document.getElementById(Object.keys(found)[0])?.focus()
      return
    }
    if (pendingPartner) {
      setSaveError('')
      setMappingWarning(`${pendingPartner} is selected but not added. Select Add, or reset the dropdown, then save.`)
      const addButton = document.getElementById('mapping-add')
      // Centred, so the sticky Save bar does not cover the message.
      addButton?.scrollIntoView({ block: 'center' })
      addButton?.focus({ preventScroll: true })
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
        state: { notice: `${master.singular} ${clean(values[master.codeField])} saved.` },
      })
    } catch (e) {
      setSaveError((e as Error).message)
      const taken = e instanceof ApiError && e.status === 409 && e.message.includes(' code ')
      if (e instanceof ApiError) setErrors(taken ? { [master.codeField]: e.message } : e.fields)
      setSaving(false)
      window.scrollTo({ top: 0 })
      if (taken) document.getElementById(master.codeField)?.focus({ preventScroll: true })
    }
  }

  function control(f: Field) {
    const common = {
      id: f.name,
      className: 'input',
      'aria-invalid': errors[f.name] ? true : undefined,
      'aria-describedby': errors[f.name] ? `${f.name}-error` : undefined,
      'aria-required': f.required || undefined,
      value: values[f.name],
      disabled: readOnly,
      placeholder: readOnly ? '—' : undefined,
      maxLength: f.maxLength,
    }
    if (f.kind === 'lookup') {
      return (
        <LookupSelect
          // A new parent starts the control afresh, dropping any half-typed new value.
          key={`${resetCount}-${f.parent ? values[f.parent] : ''}`}
          id={f.name}
          type={f.lookup!}
          label={f.label}
          value={values[f.name]}
          parentId={f.parent ? values[f.parent] : undefined}
          parentLabel={fields.find((p) => p.name === f.parent)?.label}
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

  return (
    <form onSubmit={(e) => void submit(e)} noValidate data-readonly={readOnly || undefined} className="space-y-4">
      {record?.systemEntryDate && (
        <p className="panel-note">
          Entered {new Date(String(record.systemEntryDate)).toLocaleString()}
        </p>
      )}
      <ErrorBanner message={saveError} />
      <SectionNav titles={[...master.sections.map((s) => s.title), ...(isItem ? [MAPPINGS] : !isItem && readOnly ? [MAPPED] : [])]} />
      {master.sections.map((section) => (
        <section key={section.title} id={sectionId(section.title)} className="panel scroll-mt-14">
          <div className="panel-header">
            <h2 className="panel-title">{section.title}</h2>
          </div>
          <div className="grid items-start gap-x-4 gap-y-3 p-4 md:grid-cols-2 xl:grid-cols-3">
            {section.fields.map((f) => (
              <div key={f.name} className={f.kind === 'textarea' ? 'md:col-span-2 xl:col-span-3' : ''}>
                <label htmlFor={f.name} className="label">
                  {f.label}{f.required && !readOnly && <span aria-hidden="true" className="text-danger"> *</span>}
                </label>
                {control(f)}
                {errors[f.name] && <p id={`${f.name}-error`} className="mt-1 text-xs text-danger">{errors[f.name]}</p>}
              </div>
            ))}
          </div>
        </section>
      ))}
      {unlinked.length > 0 && (
        <p className="panel-note">
          Stored text without a linked value: {unlinked.map(([t]) => `${t}: ${record![t]}`).join(', ')}
        </p>
      )}
      {isItem && (
        <div id={sectionId(MAPPINGS)} className="scroll-mt-14">
        <MappingSection key={resetCount} rows={mappings} readOnly={readOnly} warning={mappingWarning}
          onChange={setMappings}
          onPendingChange={(label) => { setPendingPartner(label); setMappingWarning('') }} />
        </div>
      )}
      {!isItem && readOnly && record && (
        <div id={sectionId(MAPPED)} className="scroll-mt-14">
          <MappedItems partner={master.route === 'customers' ? 'customer' : 'supplier'} partnerId={record.id} />
        </div>
      )}
      <div className="sticky bottom-0 z-10 -mb-5 flex items-center justify-end gap-2 rounded-t-[10px] border border-b-0 border-line bg-surface px-4 py-3">
        {readOnly ? (
          <>
            <Link className="btn" to={`/${master.route}`}>Back to list</Link>
            {/* A distinct key stops React reusing this node as the submit button. */}
            {canEdit && <Link key="edit" className="btn btn-primary" to={`/${master.route}/${record!.id}/edit`}>Edit</Link>}
          </>
        ) : (
          <>
            {dirty && <span data-dirty className="panel-note mr-auto">Unsaved changes</span>}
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
