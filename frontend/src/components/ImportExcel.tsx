import { useState, type FormEvent } from 'react'
import { ApiError, csrfHeader, SESSION_EXPIRED } from '../api'
import type { Master } from '../masters'
import { Icon } from './Icon'
import { ErrorBanner, Modal } from './ui'

interface Result {
  created: number
  customerMappings: number
  supplierMappings: number
}

async function upload(route: Master['route'], file: File): Promise<Result> {
  const body = new FormData()
  body.append('file', file)
  let response: Response
  try {
    response = await fetch(`/api/${route}/import`, { method: 'POST', headers: csrfHeader(), body })
  } catch {
    throw new ApiError('Cannot reach the server. Check that the backend is running and try again.')
  }
  if (!response.ok) {
    if (response.status === 401) window.dispatchEvent(new Event(SESSION_EXPIRED))
    const problem = await response.json().catch(() => null)
    throw new ApiError(
      response.status === 413 ? 'The file is larger than 5 MB.' : problem?.detail ?? 'Could not import the file.',
      problem?.errors,
      response.status,
    )
  }
  return response.json()
}

export function ImportExcel({ master, onImported }: { master: Master; onImported: () => void }) {
  const [open, setOpen] = useState(false)
  return (
    <>
      <button type="button" className="btn" onClick={() => setOpen(true)}>
        <Icon name="upload" className="size-4" />
        Import Excel
      </button>
      {open && <ImportDialog master={master} onImported={onImported} onClose={() => setOpen(false)} />}
    </>
  )
}

function ImportDialog({ master, onImported, onClose }: {
  master: Master
  onImported: () => void
  onClose: () => void
}) {
  const [file, setFile] = useState<File | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const [result, setResult] = useState<Result | null>(null)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!file || busy) return
    setBusy(true)
    setError(null)
    try {
      setResult(await upload(master.route, file))
      onImported()
    } catch (e) {
      setError(e instanceof ApiError ? e : new ApiError('Could not import the file.'))
    } finally {
      setBusy(false)
    }
  }

  const rows = Object.entries(error?.fields ?? {})
  const close = () => { if (!busy) onClose() }

  return (
    <Modal title={`Import ${master.title} from Excel`} onClose={close}>
      {result ? (
        <>
          <p role="status" className="text-sm font-medium text-ink">
            Imported {result.created} record(s).
            {master.route === 'items' && ` Mappings added: ${result.customerMappings} customer, ${result.supplierMappings} supplier.`}
          </p>
          <div className="flex justify-end">
            <button type="button" className="btn btn-primary" autoFocus onClick={onClose}>Done</button>
          </div>
        </>
      ) : (
        <form className="space-y-4" onSubmit={(e) => void submit(e)}>
          <p className="text-sm text-muted">
            Adds new records only; existing codes are never overwritten. If any row has a problem, nothing is
            saved. Dropdown values must already exist.{' '}
            <a className="font-medium text-brand-hover underline" href={`/api/${master.route}/import/template`} download>
              Download template
            </a>
          </p>
          <input
            type="file"
            aria-label="Excel file"
            accept=".xlsx"
            className="block w-full text-sm text-ink file:mr-3 file:rounded-md file:border file:border-line file:bg-surface file:px-3 file:py-1.5 file:text-[13px] file:font-medium file:text-ink"
            disabled={busy}
            onChange={(e) => { setFile(e.target.files?.[0] ?? null); setError(null) }}
          />
          <ErrorBanner message={error?.message} />
          {rows.length > 0 && (
            <ul className="max-h-48 space-y-1 overflow-y-auto rounded-md border border-line p-2 text-[13px] text-ink">
              {rows.map(([where, message]) => (
                <li key={where} className="wrap-anywhere"><span className="font-medium">{where}:</span> {message}</li>
              ))}
            </ul>
          )}
          <div className="flex justify-end gap-2">
            <button type="button" className="btn" disabled={busy} onClick={close}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={!file || busy}>
              {busy ? 'Importing…' : 'Import'}
            </button>
          </div>
        </form>
      )}
    </Modal>
  )
}
