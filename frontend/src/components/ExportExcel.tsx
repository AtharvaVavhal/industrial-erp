import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { SESSION_EXPIRED } from '../api'
import type { Master } from '../masters'
import { Icon } from './Icon'
import { ErrorBanner } from './ui'

export function ExportExcel({ master }: { master: Master }) {
  const [params] = useSearchParams()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  async function download() {
    if (busy) return
    setBusy(true)
    setError('')
    setSuccess('')
    try {
      let response: Response
      try {
        response = await fetch(`/api/${master.route}/export?q=${encodeURIComponent(params.get('q') ?? '')}`)
      } catch {
        throw new Error('Cannot reach the server. Check that the backend is running and try again.')
      }
      if (!response.ok) {
        if (response.status === 401) window.dispatchEvent(new Event(SESSION_EXPIRED))
        const problem = await response.json().catch(() => null)
        throw new Error(problem?.detail ?? 'Could not export Excel. Please try again.')
      }
      if (!response.headers.get('Content-Type')?.includes('application/vnd.openxmlformats-officedocument.spreadsheetml.sheet')) {
        throw new Error('The server did not return an Excel file. Please try again.')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `${master.singular.toLowerCase()}-master.xlsx`
      document.body.append(link)
      link.click()
      link.remove()
      // Allow the browser to start the download before releasing its object URL.
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
      setSuccess(`${master.title} Excel download started.`)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not export Excel. Please try again.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="flex flex-col items-start gap-2 sm:items-end">
      <button type="button" className="btn" disabled={busy} aria-busy={busy} onClick={() => void download()}>
        {busy
          ? <span aria-hidden="true" className="size-4 animate-spin rounded-full border-2 border-line border-t-brand motion-reduce:animate-none" />
          : <Icon name="download" />}
        {busy ? 'Exporting…' : 'Export Excel'}
      </button>
      {busy && <p role="status" className="text-[13px] text-muted">Preparing all matching records…</p>}
      {success && <p role="status" className="flex items-center gap-1 text-[13px] text-green-800"><Icon name="check" />{success}</p>}
      <ErrorBanner message={error} />
    </div>
  )
}
