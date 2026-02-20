# URL Shortener (Spring Boot 4)

Production-minded URL shortener implementation using:

- Java 21
- Spring Boot 4.0.3
- PostgreSQL (source of truth)
- Redis (cache, rate limiting, async analytics buffering)

## Implemented Endpoints

- `POST /api/v1/links`
  - Create short link
  - Optional `customAlias`, `expiresAt`, `metadata`, `redirectStatus`
  - Optional `Idempotency-Key` header
- `GET /api/v1/links/{code}`
  - Inspect link mapping
- `PATCH /api/v1/links/{code}`
  - Update expiration, disable/enable, redirect status, metadata
- `GET /api/v1/links/{code}/stats`
  - Aggregate stats (`clicksTotal`, `lastClickedAt`)
- `GET /{code}`
  - Public redirect endpoint

## Security

- `/api/v1/**` requires `Authorization: Bearer <api-key>`
- Default dev key: `dev-api-key` (configure in `application.yml`)

## Running

1. Start PostgreSQL and Redis.
2. Optionally override credentials via environment variables:
   - `SHORTENER_DB_URL`
   - `SHORTENER_DB_USERNAME`
   - `SHORTENER_DB_PASSWORD`
   - `SHORTENER_REDIS_HOST`
   - `SHORTENER_REDIS_PORT`
3. Run:

```bash
mvn spring-boot:run
```

### Quick local stack (Docker)

```bash
docker compose up -d
```

This starts:

- PostgreSQL on `localhost:5432` with `shortener/shortener` and DB `shortener`
- Redis on `localhost:6379`

## Notes

- Code generation default: PostgreSQL sequence ID -> Base62.
- `UNIQUE(code)` enforced in DB.
- Redirect for missing/expired/disabled links returns `404`.
- Rate-limited requests return `429` with `Retry-After`.
- Analytics writes are decoupled from redirect path and flushed periodically.
