export interface Business { id:string; name:string; category:string; city:string; locality:string; phone:string|null; whatsapp:string|null; email:string|null; source:string; claimed:boolean; externalId:string|null; yearsInBusiness:number; rating:number|null; reviewCount:number; startingPrice:number|null; verified:boolean; distanceKm:number|null; latitude:number|null; longitude:number|null }
export interface Page<T> { items:T[]; page:number; size:number; total:number }
export interface Place { id:string; name:string; category:string; phone:string|null; openingHours:string|null; address:string|null; latitude:number; longitude:number; distanceKm:number|null; source:string }
export async function searchBusinesses(params: Record<string,string>): Promise<Page<Business>> {
  const res = await fetch('/api/businesses/search?' + new URLSearchParams(params))
  if (!res.ok) throw new Error('Search failed')
  return res.json()
}
export async function fetchNearbyPlaces(params: Record<string,string>): Promise<Place[]> {
  const res = await fetch('/api/places/nearby?' + new URLSearchParams(params))
  if (!res.ok) throw new Error('Places lookup failed')
  return res.json()
}
