import { useEffect, useRef } from 'react'
import * as L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { Business, Place } from './api'

interface Props { items: Business[]; places: Place[]; user: { lat: number; lng: number } | null; hoverId: string | null; onSelect: (id: string) => void }

export default function MapView({ items, places, user, hoverId, onSelect }: Props) {
  const el = useRef<HTMLDivElement>(null)
  const map = useRef<L.Map | null>(null)
  const layer = useRef<L.LayerGroup | null>(null)
  const markers = useRef<Map<string, L.CircleMarker>>(new Map())

  useEffect(() => {
    if (!el.current) return
    const m = L.map(el.current).setView([22.5, 79], 5)
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap contributors' }).addTo(m)
    map.current = m; layer.current = L.layerGroup().addTo(m)
    return () => { m.remove(); map.current = null; layer.current = null }
  }, [])

  useEffect(() => {
    const g = layer.current, m = map.current
    if (!g || !m) return
    g.clearLayers(); markers.current.clear()
    const pts: L.LatLngExpression[] = []
    places.forEach(p => {
      L.circleMarker([p.latitude, p.longitude], { radius: 5, color: '#8A7B6A', fillColor: '#C9BBA6', fillOpacity: 0.7, weight: 1 })
        .bindTooltip(`${p.name} (unclaimed)`).addTo(g)
      pts.push([p.latitude, p.longitude])
    })
    items.forEach(b => {
      if (b.latitude == null || b.longitude == null) return
      const c = L.circleMarker([b.latitude, b.longitude], { radius: 8, color: '#B84A00', fillColor: '#B84A00', fillOpacity: 0.8, weight: 2 })
        .bindTooltip(`${b.name}${b.startingPrice != null ? ` · ₹${b.startingPrice} onwards` : ''}`).on('click', () => onSelect(b.id)).addTo(g)
      markers.current.set(b.id, c); pts.push([b.latitude, b.longitude])
    })
    if (user) { L.circleMarker([user.lat, user.lng], { radius: 7, color: '#fff', weight: 3, fillColor: '#111827', fillOpacity: 1 }).bindTooltip('You are here').addTo(g); pts.push([user.lat, user.lng]) }
    if (pts.length) m.fitBounds(L.latLngBounds(pts).pad(0.2), { maxZoom: 15 })
  }, [items, places, user, onSelect])

  useEffect(() => {
    markers.current.forEach((c, id) => c.setStyle(id === hoverId ? { radius: 12, fillColor: '#16120E', color: '#16120E' } : { radius: 8, fillColor: '#B84A00', color: '#B84A00' }))
  }, [hoverId, items])

  return <div ref={el} className="map" role="region" aria-label="Map of nearby businesses" />
}
