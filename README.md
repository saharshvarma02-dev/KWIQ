# KWIQ

Location-based local business discovery platform. **Discover. Compare. Connect.**

Find nearby shops and service providers on a live map, compare ratings and starting prices, and contact them directly.

> Portfolio project. Listings marked "Demo listing" are fictional. Real listings are imported from OpenStreetMap and shown as "Unclaimed".

<!-- Add 2-3 screenshots here -->

## Features
- **Auth:** email + password (BCrypt, JWT, role-based: customer / business owner) and **Sign in with Google** (ID token verified server-side against Google's keys).
- **Search:** text, category, city, rating and verified filters; relevance / rating / price / newest sorting; pagination.
- **Nearby search:** browser geolocation, radius filter and nearest-first sorting (bounding-box prefilter + haversine distance).
- **Map:** Leaflet + OpenStreetMap with markers, hover highlighting and directions links.
- **Live nearby places:** unclaimed shops from OpenStreetMap (Overpass API) via a cached backend proxy.
- **Real data import:** idempotent OSM ingestion pipeline for Janakpuri and Dwarka (Delhi) with tag-to-category mapping, deduplication, and retry/fallback across Overpass servers. No ratings or prices are invented for real businesses.
- **Business sign-up:** owners register with business details, which creates a pending listing.
- **UI:** cream / black / burnt-orange design, scroll reveal animations, animated search suggestions panel, responsive layouts.

## Tech stack
Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA, PostgreSQL, React 18, TypeScript, Vite, Leaflet, Docker Compose.

## Run locally
```bash
cp .env.example .env     # set JWT_SECRET (32+ chars), POSTGRES_PASSWORD, GOOGLE_CLIENT_ID
docker compose up --build
```
App: http://localhost:8081 · API: http://localhost:8080

Google sign-in needs an OAuth *Web application* client ID with `http://localhost:8081` as an authorized JavaScript origin. Leave `GOOGLE_CLIENT_ID` empty to disable it.

First run with `SEED_DEV_DATA=true` (demo listings). To import real shops once, also set `IMPORT_OSM=true`, then turn it off again.

## API
| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | Register (customer or business owner) |
| POST | `/api/auth/login` | Email + password login |
| POST | `/api/auth/google` | Sign in / up with a Google ID token |
| GET | `/api/categories` | List categories |
| GET | `/api/businesses/search` | Search, filter, sort, nearby |
| GET | `/api/businesses/{id}` | Business details |
| GET | `/api/places/nearby` | Live OSM places near a coordinate |

## Not built yet
Owner dashboard and listing claims, admin approval, reviews, favorites, service requests, image uploads, tests/CI, database migrations (Flyway).

## Data and attribution
Map data © OpenStreetMap contributors (ODbL). Real listings are imported from OpenStreetMap and may be incomplete or out of date.

## Security notes
This is a development build. Before any real deployment: HTTPS, rate limiting, email verification, secret management and a dedicated security pass are required.