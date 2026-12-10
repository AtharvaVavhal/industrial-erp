import { useEffect, useState, type ReactNode, type SubmitEvent } from 'react'
import { api, ApiError, csrfHeader, SESSION_EXPIRED } from '../api'
import { AuthContext, type CurrentUser } from '../auth'
import { ErrorBanner, Loading, Modal } from './ui'

async function signIn(username: string, password: string) {
  // Any request sets the CSRF cookie, which the sign-in post must echo back.
  await fetch('/api/auth/me')
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    headers: csrfHeader(),
    body: new URLSearchParams({ username, password }),
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail ?? 'Could not sign in. Check that the backend is running.')
  }
  return api<CurrentUser>('/auth/me')
}

function LoginForm({ onSignedIn }: { onSignedIn: (user: CurrentUser) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: SubmitEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      onSignedIn(await signIn(username, password))
    } catch (e) {
      setError((e as Error).message)
      setBusy(false)
    }
  }

  return (
    <form onSubmit={(e) => void submit(e)} className="space-y-3">
      <ErrorBanner message={error} />
      <label className="label">
        Username
        <input className="input mt-1 font-normal" autoComplete="username" autoFocus required
          value={username} onChange={(e) => setUsername(e.target.value)} />
      </label>
      <label className="label">
        Password
        <input className="input mt-1 font-normal" type="password" autoComplete="current-password" required
          value={password} onChange={(e) => setPassword(e.target.value)} />
      </label>
      <button type="submit" className="btn btn-primary w-full justify-center" disabled={busy}>
        {busy ? 'Signing in…' : 'Sign in'}
      </button>
    </form>
  )
}

/** Shows the app only to a signed-in user. */
export function AuthGate({ children }: { children: ReactNode }) {
  // undefined while checking, null when signed out.
  const [user, setUser] = useState<CurrentUser | null>()
  const [expired, setExpired] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api<CurrentUser>('/auth/me').then(setUser).catch((e: ApiError) => {
      if (e.status === 401) setUser(null)
      else setError(e.message)
    })
  }, [])

  useEffect(() => {
    const expire = () => setExpired(true)
    window.addEventListener(SESSION_EXPIRED, expire)
    return () => window.removeEventListener(SESSION_EXPIRED, expire)
  }, [])

  function signedIn(next: CurrentUser) {
    setExpired(false)
    setUser(next)
  }

  async function signOut() {
    try {
      await api('/auth/logout', 'POST')
    } finally {
      setExpired(false)
      setUser(null)
    }
  }

  if (!user) {
    return (
      <div className="grid min-h-screen place-items-center p-4">
        {error ? (
          <div className="space-y-3 text-center">
            <ErrorBanner message={error} />
            <button type="button" className="btn" onClick={() => window.location.reload()}>Try again</button>
          </div>
        ) : user === undefined ? <Loading /> : (
          <main className="panel w-full max-w-sm p-6">
            <h1 className="mb-4 text-lg font-semibold text-midnight">Sign in to Industrial ERP</h1>
            <LoginForm onSignedIn={signedIn} />
          </main>
        )}
      </div>
    )
  }

  return (
    <AuthContext.Provider value={{ user, signOut }}>
      {children}
      {/* Over the page, not instead of it, so half-typed forms survive. */}
      {expired && (
        <Modal title="Session expired" onClose={() => {}}>
          <p className="text-sm text-muted">Sign in again to continue. What you typed is still here.</p>
          <LoginForm onSignedIn={signedIn} />
        </Modal>
      )}
    </AuthContext.Provider>
  )
}
