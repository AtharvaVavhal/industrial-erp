import { useEffect, useRef, useState } from 'react'
import { api, ApiError, type Lookup } from '../api'
import { useApi } from '../useApi'
import { clean } from '../validation'

/** Dropdown fed by /api/lookups/{type}, with an inline "add missing value" control. */
export function LookupSelect({ id, type, label, value, parentId, parentLabel, readOnly, onChange }: {
  id: string
  type: string
  label: string
  value: string
  parentId?: string
  /** Set for dependent dropdowns (state needs a country, and so on). */
  parentLabel?: string
  readOnly: boolean
  onChange: (value: string) => void
}) {
  const needsParent = parentLabel !== undefined
  const blocked = needsParent && !parentId
  const { data, error, loading, reload } = useApi<Lookup[]>(
    blocked ? null : `/lookups/${type}${needsParent ? `?parentId=${parentId}` : ''}`,
  )
  const [draft, setDraft] = useState<string | null>(null)
  const [addError, setAddError] = useState('')
  const addButton = useRef<HTMLButtonElement>(null)
  // The form remounts this component when the parent changes; a request still in flight
  // from before must not select a value that belongs to the old parent.
  const mounted = useRef(true)
  useEffect(() => {
    mounted.current = true
    return () => { mounted.current = false }
  }, [])

  const placeholder = readOnly && !loading && !error ? '—'
    : blocked ? `Select a ${parentLabel?.toLowerCase()} first`
    : loading ? 'Loading…'
      : error ? 'Could not load values'
        : data?.length === 0 && !readOnly ? 'No values yet, use + to add'
          : '--Select--'

  async function add() {
    if (draft === null) return
    if (!clean(draft)) {
      setAddError(`Enter a name for the new ${label}.`)
      return
    }
    try {
      const created = await api<Lookup>(`/lookups/${type}`, 'POST', {
        name: draft,
        parentId: needsParent ? Number(parentId) : null,
      })
      if (!mounted.current) return
      reload()
      onChange(String(created.id))
      setDraft(null)
      setAddError('')
    } catch (e) {
      const duplicate = e instanceof ApiError && e.status === 409
      setAddError(duplicate ? `'${clean(draft)}' already exists in ${label}.` : (e as Error).message)
    }
  }

  function close() {
    setDraft(null)
    setAddError('')
    addButton.current?.focus()
  }

  return (
    <>
      <div className="flex gap-2">
        <select
          id={id}
          className="input"
          value={data?.some((o) => String(o.id) === value) ? value : ''}
          disabled={readOnly || blocked}
          onChange={(e) => onChange(e.target.value)}
        >
          <option value="">{placeholder}</option>
          {data?.map((o) => <option key={o.id} value={o.id}>{o.name}</option>)}
        </select>
        {!readOnly && (
          <button ref={addButton} type="button" className="btn w-9 shrink-0 px-0 text-base text-muted" aria-label={`Add ${label}`} title={`Add ${label}`}
            disabled={blocked} onClick={() => setDraft('')}>+</button>
        )}
      </div>
      {draft !== null && !blocked && (
        <div className="mt-2 flex gap-2">
          <input
            autoFocus
            className="input"
            aria-label={`New ${label}`}
            placeholder={`New ${label}`}
            value={draft}
            onChange={(e) => { setDraft(e.target.value); setAddError('') }}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault()
                void add()
              }
              if (e.key === 'Escape') close()
            }}
          />
          <button type="button" className="btn btn-primary" onClick={() => void add()}>Add</button>
          <button type="button" className="btn w-9 shrink-0 px-0" aria-label="Cancel adding" onClick={close}>×</button>
        </div>
      )}
      {(addError || error) && <p role="alert" className="mt-1 text-xs text-danger">{addError || error}</p>}
    </>
  )
}
