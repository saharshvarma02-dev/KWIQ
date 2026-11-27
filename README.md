# KWIQ
Location-based local business discovery and comparison platform. Discover. Compare. Connect.

## Status: MVP core (v0.1)
Built: JWT auth (register/login, BCrypt, roles), global error handling, database-driven categories, business search
(text/city/category/verified/min-rating filters; relevance/rating/price/recent sorting; pagination; haversine distance), dev seed data,
React+Vite+TS front end (hero search, results, call/WhatsApp), Docker Compose.

Not yet built: business owner CRUD, reviews, favorites, service requests, verification workflow, admin APIs, analytics/contact events,
image uploads, Tailwind/GSAP/Lenis, remaining homepage sections, Flyway migrations, tests, docs/*.md.
Backend and front end have NOT been compiled or run yet.

## Run
    cp .env.example .env   # edit secrets
    docker compose up --build   # UI :8081, API :8080
Local dev: `cd backend && mvn spring-boot:run` (needs Postgres + env vars from .env.example), `cd frontend && npm install && npm run dev`.

## API
POST /api/auth/register, POST /api/auth/login, GET /api/categories, GET /api/businesses/search, GET /api/businesses/{id}
