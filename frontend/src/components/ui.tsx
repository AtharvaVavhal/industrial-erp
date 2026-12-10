import { useEffect, useRef, type ReactNode } from 'react'
import { Icon, type IconName } from './Icon'

export function ErrorBanner({ message }: { message?: string }) {
  if (!message) return null
  return (
    <div role="alert" className="flex items-start gap-2 rounded-md border border-danger/30 bg-red-50 px-3 py-2 text-[13px] text-red-800">
      <Icon name="alert" className="mt-0.5 size-4 text-danger" />
      <span>{message}</span>
    </div>
  )
}

export function Loading({ label = 'Loading…' }: { label?: string }) {
  return (
    <span role="status" className="inline-flex items-center gap-2 text-[13px] text-muted">
      <span aria-hidden="true" className="size-4 animate-spin rounded-full border-2 border-line border-t-brand" />
      {label}
    </span>
  )
}

export function EmptyState({ icon = 'empty', title, children }: { icon?: IconName; title: string; children?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-2 py-6 text-center">
      <Icon name={icon} className="size-7 text-muted/60" />
      <p className="text-sm font-medium text-ink">{title}</p>
      {children}
    </div>
  )
}

/** Native modal dialog: traps focus, makes the page inert and closes on Escape. */
export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = ref.current
    if (dialog && !dialog.open) dialog.showModal()
    return () => dialog?.close()
  }, [])

  return (
    <dialog ref={ref} aria-label={title}
      onCancel={(event) => { event.preventDefault(); onClose() }}
      className="panel m-auto w-[calc(100%-2rem)] max-w-md p-5 text-ink shadow-xl backdrop:bg-midnight/40">
      <h2 className="text-base font-semibold text-midnight">{title}</h2>
      <div className="mt-2 space-y-4">{children}</div>
    </dialog>
  )
}

export function ConfirmDelete({ what, warning, error, busy, onConfirm, onCancel }: {
  what: string
  /** What else the delete removes. */
  warning?: string
  error?: string
  busy: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  return (
    <Modal title="Confirm delete" onClose={onCancel}>
      <p className="text-sm text-muted">Delete {what}? This cannot be undone.</p>
      {warning && <p className="text-sm font-medium text-ink">{warning}</p>}
      <ErrorBanner message={error} />
      <div className="flex justify-end gap-2">
        <button type="button" className="btn" autoFocus onClick={onCancel}>Cancel</button>
        <button type="button" className="btn btn-danger" disabled={busy} onClick={onConfirm}>Delete</button>
      </div>
    </Modal>
  )
}

export function ConfirmDiscard({ onDiscard, onKeep }: { onDiscard: () => void; onKeep: () => void }) {
  return (
    <Modal title="Unsaved changes" onClose={onKeep}>
      <p className="text-sm text-muted">Leave this form and discard your changes?</p>
      <div className="flex justify-end gap-2">
        <button type="button" className="btn" autoFocus onClick={onKeep}>Keep editing</button>
        <button type="button" className="btn btn-danger" onClick={onDiscard}>Discard changes</button>
      </div>
    </Modal>
  )
}
