import { Link } from 'react-router-dom'
import { useAuth } from './auth'

export default function AuthNav() {
  const { session, logout } = useAuth()
  return session ? (
    <nav className="navlinks" aria-label="Account">
      <span className="muted">Hi, {session.name.split(' ')[0]}</span>
      <button className="btn" onClick={logout}>Sign out</button>
    </nav>
  ) : (
    <nav className="navlinks" aria-label="Account">
      <Link className="btn" to="/login">Sign in</Link>
      <Link className="btn primary" to="/register">Get started</Link>
    </nav>
  )
}
