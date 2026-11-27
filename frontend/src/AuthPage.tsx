import { FormEvent, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth, Role } from './auth'
import GoogleButton from './GoogleButton'

interface Cat { id: string; name: string }

export default function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const { login, register, googleLogin } = useAuth(); const navigate = useNavigate()
  const [role, setRole] = useState<Role>('CUSTOMER')
  const [name, setName] = useState(''); const [email, setEmail] = useState(''); const [password, setPassword] = useState('')
  const [phone, setPhone] = useState('')
  const [businessName, setBusinessName] = useState(''); const [categoryId, setCategoryId] = useState('')
  const [city, setCity] = useState(''); const [locality, setLocality] = useState('')
  const [cats, setCats] = useState<Cat[]>([])
  const [err, setErr] = useState(''); const [busy, setBusy] = useState(false)
  const isLogin = mode === 'login'
  const isBiz = !isLogin && role === 'BUSINESS_OWNER'

  useEffect(() => {
    if (!isBiz || cats.length) return
    fetch('/api/categories').then(r => (r.ok ? r.json() : [])).then(setCats).catch(() => setCats([]))
  }, [isBiz, cats.length])

  async function run(fn: () => Promise<void>) {
    setBusy(true); setErr('')
    try { await fn(); navigate('/explore') } catch (e) { setErr(e instanceof Error ? e.message : 'Something went wrong') } finally { setBusy(false) }
  }
  const submit = (e: FormEvent) => {
    e.preventDefault()
    run(() => isLogin
      ? login(email, password)
      : register({ name, email, password, role, phone, ...(isBiz ? { businessName, categoryId, city, locality } : {}) }))
  }

  return (
    <main className="split">
      <aside className="brandpanel">
        <h1 className="logo" aria-label="KWIQ">KWI<span>Q</span></h1>
        <p className="tag">Discover. Compare. Connect.</p>
        <p>Find trusted local businesses near you, compare services and pricing, and connect directly.</p>
        <ul>
          <li>See businesses around you on a live map</li>
          <li>Compare ratings and starting prices</li>
          <li>Call or WhatsApp them directly</li>
        </ul>
      </aside>
      <section className="authwrap">
        <div className="auth">
          <h2>{isLogin ? 'Welcome back' : 'Create your account'}</h2>
          <p className="muted">{isLogin ? 'Sign in to save shops, request services and leave reviews.' : 'Who are you signing up as?'}</p>
          {!isLogin && (
            <div className="seg" role="radiogroup" aria-label="Account type">
              <button type="button" role="radio" aria-checked={role === 'CUSTOMER'} className={role === 'CUSTOMER' ? 'on' : ''} onClick={() => setRole('CUSTOMER')}>I’m a customer</button>
              <button type="button" role="radio" aria-checked={role === 'BUSINESS_OWNER'} className={role === 'BUSINESS_OWNER' ? 'on' : ''} onClick={() => setRole('BUSINESS_OWNER')}>I own a business</button>
            </div>
          )}
          <div style={{ marginTop: 18 }}><GoogleButton onCredential={c => run(() => googleLogin(c, role))} onError={setErr} /></div>
          <div className="divider">or</div>
          <form onSubmit={submit}>
            {!isLogin && <><label htmlFor="name">{isBiz ? 'Your name' : 'Name'}</label><input id="name" required autoComplete="name" value={name} onChange={e => setName(e.target.value)} /></>}
            <label htmlFor="email">Email</label>
            <input id="email" type="email" required autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} />
            {!isLogin && (
              <>
                <label htmlFor="phone">Phone number</label>
                <input id="phone" type="tel" required autoComplete="tel" pattern="[+0-9() \-]{7,20}" title="Digits, spaces, + ( ) and - only" value={phone} onChange={e => setPhone(e.target.value)} />
                <div className={`collapse ${isBiz ? 'open' : ''}`} aria-hidden={!isBiz}>
                  <div className="collapse-inner">
                    <p className="sub">Business details</p>
                    <label htmlFor="bname">Business name</label>
                    <input id="bname" required={isBiz} maxLength={200} value={businessName} onChange={e => setBusinessName(e.target.value)} />
                    <label htmlFor="bcat">Category</label>
                    <select id="bcat" required={isBiz} value={categoryId} onChange={e => setCategoryId(e.target.value)}>
                      <option value="">Choose a category</option>
                      {cats.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
                    </select>
                    <label htmlFor="bcity">City</label>
                    <input id="bcity" required={isBiz} maxLength={100} autoComplete="address-level2" value={city} onChange={e => setCity(e.target.value)} />
                    <label htmlFor="barea">Area / locality</label>
                    <input id="barea" maxLength={100} placeholder="e.g. Janakpuri" value={locality} onChange={e => setLocality(e.target.value)} />
                  </div>
                </div>
              </>
            )}
            <label htmlFor="password">Password</label>
            <input id="password" type="password" required minLength={isLogin ? 1 : 8} autoComplete={isLogin ? 'current-password' : 'new-password'} value={password} onChange={e => setPassword(e.target.value)} />
            {err && <p role="alert" className="err">{err}</p>}
            <button className="btn primary" disabled={busy} style={{ justifyContent: 'center' }}>
              {busy ? 'Please wait…' : isLogin ? 'Sign in' : isBiz ? 'Create business account' : 'Create account'}
            </button>
          </form>
          <p className="muted">{isLogin ? <>New here? <Link to="/register">Create an account</Link></> : <>Already have an account? <Link to="/">Sign in</Link></>}</p>
          <p className="muted"><Link to="/explore">Browse without an account →</Link></p>
        </div>
      </section>
    </main>
  )
}