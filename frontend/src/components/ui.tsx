export function ErrorBanner({ message }: { message?: string }) {
  if (!message) return null
  return (
    <div role="alert" className="rounded border border-red-300 bg-red-50 px-3 py-2 text-sm text-red-800">
      {message}
    </div>
  )
}

export function ConfirmDelete({ what, error, busy, onConfirm, onCancel }: {
  what: string
  error?: string
  busy: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  return (
    <div className="fixed inset-0 z-10 flex items-center justify-center bg-slate-900/50 p-4">
      <div role="dialog" aria-modal="true" aria-label="Confirm delete" className="panel w-full max-w-md space-y-3 p-4">
        <h2 className="font-semibold">Confirm delete</h2>
        <p className="text-sm">Delete {what}? This cannot be undone.</p>
        <ErrorBanner message={error} />
        <div className="flex justify-end gap-2">
          <button type="button" className="btn" onClick={onCancel}>Cancel</button>
          <button type="button" className="btn btn-danger" disabled={busy} onClick={onConfirm}>Delete</button>
        </div>
      </div>
    </div>
  )
}

export function ConfirmDiscard({ onDiscard, onKeep }: { onDiscard: () => void; onKeep: () => void }) {
  return (
    <div className="fixed inset-0 z-10 flex items-center justify-center bg-slate-900/50 p-4">
      <div role="dialog" aria-modal="true" aria-label="Unsaved changes" className="panel w-full max-w-md space-y-3 p-4">
        <h2 className="font-semibold">Unsaved changes</h2>
        <p className="text-sm">Leave this form and discard your changes?</p>
        <div className="flex justify-end gap-2">
          <button type="button" className="btn" autoFocus onClick={onKeep}>Keep editing</button>
          <button type="button" className="btn btn-danger" onClick={onDiscard}>Discard changes</button>
        </div>
      </div>
    </div>
  )
}
