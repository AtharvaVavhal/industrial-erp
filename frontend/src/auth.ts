import { createContext, useContext } from 'react'

export interface CurrentUser {
  username: string
  role: 'ADMIN' | 'VIEWER'
}

export const AuthContext = createContext<{ user: CurrentUser; signOut: () => Promise<void> } | null>(null)

/** Only for components inside AuthGate. The server enforces the same rule on every write. */
export function useAuth() {
  const auth = useContext(AuthContext)!
  return { ...auth, canEdit: auth.user.role === 'ADMIN' }
}
