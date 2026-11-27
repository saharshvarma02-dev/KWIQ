import { CSSProperties, useCallback, useEffect, useState } from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { Search, BadgeCheck, Star, Phone, MessageCircle, LocateFixed, Navigation, History as HistoryIcon, TrendingUp, Mail } from 'lucide-react'
import { Business, Place, searchBusinesses, fetchNearbyPlaces } from './api'
import MapView from './MapView'
import { useReveal } from './useReveal'
import AuthNav from './AuthNav'
import AuthPage from './AuthPage'
import { useAuth } from './auth'

type Coords = { lat: number; lng: number }
const dirUrl = (lat: number | null, lng: number | null) => `https://www.google.com/maps/dir/?api=1&destination=${lat},${lng}`

function BusinessCard({ b, onHover }: { b: Business; onHover: (id: string | null) => void }) {
  return (
    <article id={`b-${b.id}`} className="card reveal" onMouseEnter={() => onHover(b.id)} onMouseLeave={() => onHover(null)}>
      <h3>{b.name} {b.verified && <BadgeCheck size={16} className="ok" aria-label="Verified" />}</h3>
      {b.source === 'DEMO' && <span className="tagpill">Demo listing</span>}
      {b.source === 'OSM' && !b.claimed && <span className="tagpill">Unclaimed · OpenStreetMap</span>}
      <p className="muted">{b.category} · {b.locality}, {b.city}{b.distanceKm != null && ` · ${b.distanceKm} km away`}</p>
      <p>{b.rating != null
        ? <><Star size={14} className="star" /> {b.rating} ({b.reviewCount}){b.yearsInBusiness > 0 && ` · ${b.yearsInBusiness} yrs`}</>
        : <span className="muted">No ratings yet</span>}</p>
      <p>{b.startingPrice != null
        ? <><strong>₹{b.startingPrice} onwards</strong> <span className="muted">· starting price, final quote may vary</span></>
        : <span className="muted">Price on request</span>}</p>
      <div className="row">
        {b.phone && <a className="btn" href={`tel:${b.phone}`}><Phone size={14} /> Call</a>}
        {b.whatsapp && <a className="btn" href={`https://wa.me/${b.whatsapp.replace(/\D/g, '')}`} target="_blank" rel="noreferrer"><MessageCircle size={14} /> WhatsApp</a>}
        {b.email && <a className="btn" href={`mailto:${b.email}`}><Mail size={14} /> Email</a>}
        {b.latitude != null && <a className="btn" href={dirUrl(b.latitude, b.longitude)} target="_blank" rel="noreferrer"><Navigation size={14} /> Directions</a>}
      </div>
      {b.source === 'OSM' && !b.phone && !b.email && <p className="muted">No contact details listed yet.</p>}
    </article>
  )
}

function PlaceCard({ p }: { p: Place }) {
  return (
    <article className="card reveal">
      <h3>{p.name}</h3>
      <p className="muted">{p.category}{p.distanceKm != null && ` · ${p.distanceKm} km away`}{p.address && ` · ${p.address}`}</p>
      {p.openingHours && <p className="muted">Hours: {p.openingHours}</p>}
      <div className="row">
        {p.phone ? <a className="btn" href={`tel:${p.phone}`}><Phone size={14} /> {p.phone}</a> : <span className="muted">No phone listed</span>}
        <a className="btn" href={dirUrl(p.latitude, p.longitude)} target="_blank" rel="noreferrer"><Navigation size={14} /> Directions</a>
      </div>
    </article>
  )
}

const RECENT_KEY = 'kwiq.recent'
const POPULAR = ['Plumbing', 'Electrician', 'AC Repair', 'Salon', 'Mobile Repair', 'Carpenter']
function loadRecent(): string[] {
  try { const v = JSON.parse(localStorage.getItem(RECENT_KEY) || '[]'); return Array.isArray(v) ? v.slice(0, 5) : [] } catch { return [] }
}

function Home() {
  const [q, setQ] = useState(''); const [city, setCity] = useState(''); const [sort, setSort] = useState('relevance')
  const [radius, setRadius] = useState('25'); const [coords, setCoords] = useState<Coords | null>(null)
  const [geo, setGeo] = useState<'idle' | 'asking' | 'granted' | 'denied'>('idle'); const [geoMsg, setGeoMsg] = useState('')
  const [hoverId, setHoverId] = useState<string | null>(null); const [view, setView] = useState<'list' | 'map'>('list')
  const [items, setItems] = useState<Business[]>([]); const [state, setState] = useState<'loading' | 'error' | 'ok'>('loading')
  const [places, setPlaces] = useState<Place[]>([]); const [placesErr, setPlacesErr] = useState(false)

  useEffect(() => {
    setState('loading')
    const params: Record<string, string> = coords
      ? { q, sort, lat: String(coords.lat), lng: String(coords.lng), radiusKm: radius }
      : { q, city, sort }
    searchBusinesses(params).then(p => { setItems(p.items); setState('ok') }).catch(() => setState('error'))
  }, [q, city, sort, radius, coords])

  useEffect(() => {
    if (!coords) { setPlaces([]); setPlacesErr(false); return }
    let live = true
    const t = setTimeout(() => {
      fetchNearbyPlaces({ lat: String(coords.lat), lng: String(coords.lng), radiusKm: String(Math.min(Number(radius), 10)), q })
        .then(p => { if (live) { setPlaces(p); setPlacesErr(false) } })
        .catch(() => { if (live) { setPlaces([]); setPlacesErr(true) } })
    }, 500)
    return () => { live = false; clearTimeout(t) }
  }, [coords, radius, q])

  const [scrolled, setScrolled] = useState(false)
  useEffect(() => {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    let raf = 0
    const on = () => {
      cancelAnimationFrame(raf)
      raf = requestAnimationFrame(() => {
        setScrolled(window.scrollY > 8)
        if (!reduce) document.documentElement.style.setProperty('--sy', String(window.scrollY))
      })
    }
    on(); window.addEventListener('scroll', on, { passive: true })
    return () => { window.removeEventListener('scroll', on); cancelAnimationFrame(raf) }
  }, [])
  useReveal([items, places])

  const [open, setOpen] = useState(false)
  const [recent, setRecent] = useState<string[]>(loadRecent)
  const commit = (term: string) => {
    const t = term.trim(); if (t.length < 3) return
    const next = [t, ...recent.filter(r => r.toLowerCase() !== t.toLowerCase())].slice(0, 5)
    setRecent(next)
    try { localStorage.setItem(RECENT_KEY, JSON.stringify(next)) } catch { /* storage unavailable */ }
  }
  const pick = (term: string) => { setQ(term); commit(term); setOpen(false) }
  const clearRecent = () => { setRecent([]); try { localStorage.removeItem(RECENT_KEY) } catch { /* ignore */ } }
  const needle = q.trim().toLowerCase()
  const recentShown = recent.filter(r => r.toLowerCase().includes(needle))
  const popularShown = POPULAR.filter(p => p.toLowerCase().includes(needle))
  const hasSuggestions = recentShown.length + popularShown.length > 0
    const extraPlaces = places.filter(p => !items.some(b => b.externalId === p.id))

  function useMyLocation() {
    if (!navigator.geolocation) { setGeo('denied'); setGeoMsg('Location isn’t supported on this device. Pick a city instead.'); return }
    setGeo('asking'); setGeoMsg('')
    navigator.geolocation.getCurrentPosition(
      p => { setCoords({ lat: p.coords.latitude, lng: p.coords.longitude }); setGeo('granted'); setSort('distance'); setCity('') },
      err => { setGeo('denied'); setGeoMsg(err.code === 1 ? 'Location permission was denied. Pick a city instead.' : 'Couldn’t get your location. Pick a city instead.') },
      { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000 })
  }
  function clearLocation() { setCoords(null); setGeo('idle'); setSort('relevance') }
  const onSelect = useCallback((id: string) => {
    setHoverId(id); setView('list'); setTimeout(() => document.getElementById(`b-${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' }), 50)
  }, [])

  return (
    <main>
      <header className={`nav ${scrolled ? 'scrolled' : ''}`}><a className="logo" href="/explore" aria-label="KWIQ home">KWI<span>Q</span></a><AuthNav /></header>
      <section className="hero">
        <h1>Find trusted local businesses <em>near you.</em></h1>
        <p className="muted">Discover nearby businesses, compare services and pricing, and connect directly.</p>
        <form className="row searchbar" role="search" onSubmit={e => e.preventDefault()}>
                    <label className="sr" htmlFor="q">Search</label>
          <div className="sfield" onBlur={e => { if (!e.currentTarget.contains(e.relatedTarget as Node | null)) { commit(q); setOpen(false) } }}>
            <input id="q" autoComplete="off" placeholder="plumber, AC repair, salon…" value={q}
              onChange={e => { setQ(e.target.value); setOpen(true) }} onFocus={() => setOpen(true)}
              onKeyDown={e => {
                if (e.key === 'Enter') { commit(q); setOpen(false); e.currentTarget.blur() }
                else if (e.key === 'Escape') setOpen(false)
              }} />
            <div className={`island ${open && hasSuggestions ? 'open' : ''}`} role="region" aria-label="Search suggestions" onMouseDown={e => e.preventDefault()}>
              {recentShown.length > 0 && (
                <section>
                  <div className="islandhead"><span>Recent</span><button type="button" onClick={clearRecent}>Clear</button></div>
                  <div className="sugs">
                    {recentShown.map((r, i) => (
                      <button key={r} type="button" className="sug" style={{ '--i': i } as CSSProperties} onClick={() => pick(r)}><HistoryIcon size={14} /> {r}</button>
                    ))}
                  </div>
                </section>
              )}
              {popularShown.length > 0 && (
                <section>
                  <div className="islandhead"><span>Popular</span></div>
                  <div className="sugs">
                    {popularShown.map((p, i) => (
                      <button key={p} type="button" className="sug" style={{ '--i': i + recentShown.length } as CSSProperties} onClick={() => pick(p)}><TrendingUp size={14} /> {p}</button>
                    ))}
                  </div>
                </section>
              )}
            </div>
          </div>
          {coords ? (
            <><label className="sr" htmlFor="radius">Radius</label>
              <select id="radius" value={radius} onChange={e => setRadius(e.target.value)}>{['5', '10', '25', '50'].map(r => <option key={r} value={r}>Within {r} km</option>)}</select></>
          ) : (
            <><label className="sr" htmlFor="city">City</label>
              <select id="city" value={city} onChange={e => setCity(e.target.value)}><option value="">All cities</option><option>Delhi</option><option>Nagpur</option><option>Mumbai</option></select></>
          )}
          <select aria-label="Sort" value={sort} onChange={e => setSort(e.target.value)}>
            {coords && <option value="distance">Nearest</option>}<option value="relevance">Relevance</option><option value="rating">Rating</option><option value="price">Price</option>{!coords && <option value="new">Recently added</option>}
          </select>
          {coords
            ? <button type="button" className="btn" onClick={clearLocation}>Clear location</button>
            : <button type="button" className="btn primary" onClick={useMyLocation} disabled={geo === 'asking'}><LocateFixed size={16} /> {geo === 'asking' ? 'Locating…' : 'Use my location'}</button>}
        </form>
        <div className="chips" aria-label="Popular searches">
          {['Plumbing', 'Electrician', 'AC Repair', 'Salon', 'Mobile Repair'].map(c => (
            <button key={c} type="button" className={`chip ${q === c ? 'on' : ''}`} onClick={() => setQ(q === c ? '' : c)}>{c}</button>
          ))}
        </div>
        {geoMsg && <p role="status" className="muted">{geoMsg}</p>}
      </section>
      <div className="tabs"><button className={view === 'list' ? 'on' : ''} onClick={() => setView('list')}>List</button><button className={view === 'map' ? 'on' : ''} onClick={() => setView('map')}>Map</button></div>
      <section className={`layout show-${view}`}>
        <div className="list">
          {state === 'loading' && <p>Loading…</p>}
          {state === 'error' && <p role="alert">Couldn't load businesses. Please try again.</p>}
          {state === 'ok' && items.length === 0 && (coords
            ? <p>No KWIQ businesses within {radius} km. <button className="btn" onClick={() => setRadius('50')}>Widen to 50 km</button></p>
            : <p>No businesses match your search.</p>)}
          {items.map(b => <BusinessCard key={b.id} b={b} onHover={setHoverId} />)}
          {coords && (
            <>
              <h2 style={{ fontFamily: 'Manrope, sans-serif', fontSize: 20 }}>Also nearby · unclaimed listings</h2>
              <p className="muted">From OpenStreetMap contributors (ODbL). Not verified by KWIQ; phone numbers and hours may be missing or out of date.</p>
              {placesErr && <p role="status" className="muted">Couldn’t load extra nearby places right now.</p>}
              {!placesErr && extraPlaces.length === 0 && <p className="muted">No other places found nearby.</p>}
              {extraPlaces.slice(0, 30).map(p => <PlaceCard key={p.id} p={p} />)}
            </>
          )}
        </div>
        <div className="mapwrap"><MapView items={items} places={extraPlaces} user={coords} hoverId={hoverId} onSelect={onSelect} /></div>
      </section>
    </main>
  )
}
export default function App() { const { session } = useAuth(); return <Routes><Route path="/" element={session ? <Navigate to="/explore" replace /> : <AuthPage mode="login" />} /><Route path="/explore" element={<Home />} /><Route path="/login" element={<AuthPage mode="login" />} /><Route path="/register" element={<AuthPage mode="register" />} /><Route path="*" element={<p style={{ padding: 40 }}>Page not found</p>} /></Routes> }
