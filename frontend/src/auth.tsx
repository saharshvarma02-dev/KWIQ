import { createContext, ReactNode, useContext, useState } from 'react'

export type Role = 'CUSTOMER' | 'BUSINESS_OWNER' | 'ADMIN'
export interface Session { token: string; name: string; email: string; role: Role }
export interface RegisterData { name: string; email: string; password: string; role: Role; phone: string; businessName?: string; categoryId?: string; city?: string; locality?: string }
interface Ctx {
  session: Session | null
  login: (email: string, password: string) => Promise<void>
  register: (data: RegisterData) => Promise<void>
  googleLogin: (credential: string, role: Role) => Promise<void>
  logout: () => void
}
const KEY = 'kwiq.auth'
const AuthCtx = createContext<Ctx | null>(null)

function load(): Session | null { try { const s = localStorage.getItem(KEY); return s ? JSON.parse(s) : null } catch { return null } }
async function post(path: string, body: unknown): Promise<Session> {
  const res = await fetch('/api/auth/' + path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.error || 'Request failed')
  return data
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(load)
  const save = (s: Session) => { try { localStorage.setItem(KEY, JSON.stringify(s)) } catch { /* storage unavailable */ } setSession(s) }
  const value: Ctx = {
    session,
    login: async (email, password) => save(await post('login', { email, password })),
    register: async (data: RegisterData) => save(await post('register', data)),
    googleLogin: async (credential, role) => save(await post('google', { credential, role })),
    logout: () => { try { localStorage.removeItem(KEY) } catch { /* ignore */ } setSession(null) },
  }
  return <AuthCtx.Provider value={value}>{children}</AuthCtx.Provider>
}
export function useAuth(): Ctx {
  const c = useContext(AuthCtx)
  if (!c) throw new Error('useAuth must be used inside AuthProvider')
  return c
}
