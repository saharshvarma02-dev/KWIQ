import { useEffect, useRef } from 'react'

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID as string | undefined
let loading: Promise<void> | null = null
function loadGsi(): Promise<void> {
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  if ((window as any).google?.accounts?.id) return Promise.resolve()
  loading ??= new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = 'https://accounts.google.com/gsi/client'; s.async = true
    s.onload = () => resolve(); s.onerror = () => reject(new Error('Google script failed to load'))
    document.head.appendChild(s)
  })
  return loading
}

export default function GoogleButton({ onCredential, onError }: { onCredential: (c: string) => void; onError: (m: string) => void }) {
  const el = useRef<HTMLDivElement>(null)
  const cb = useRef(onCredential); cb.current = onCredential
  useEffect(() => {
    if (!CLIENT_ID || !el.current) return
    let alive = true
    loadGsi().then(() => {
      if (!alive || !el.current) return
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      const gid = (window as any).google.accounts.id
      gid.initialize({ client_id: CLIENT_ID, callback: (r: { credential: string }) => cb.current(r.credential) })
      gid.renderButton(el.current, { theme: 'outline', size: 'large', text: 'continue_with', shape: 'pill', width: 320 })
    }).catch(() => onError('Couldn’t load Google sign-in. Use email instead.'))
    return () => { alive = false }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])
  if (!CLIENT_ID) return <p className="muted">Google sign-in isn’t configured yet.</p>
  return <div ref={el} className="gbtn" />
}
