# Smart Parking System

A single Spring Boot service exposing a REST API for vehicle entry/exit,
availability tracking, reservations, dynamic pricing, search, and history —
secured with JWT + role-based access control.

> **Note on "microservice":** this is delivered as one well-layered Spring
> Boot service (controller → service → repository), not a set of physically
> separate services. The assignment's endpoints all operate on one cohesive
> domain (slots/tickets), so splitting them into independently-deployed
> services would add network calls and distributed-transaction complexity
> without a real scaling or ownership boundary to justify it. If you do need
> multiple services later (e.g. a separate Pricing or Notification service),
> this codebase is already cut along those seams (`PricingService` is
> stateless and self-contained) so extraction is straightforward.

## Stack

- Java 17, Spring Boot 3.3
- Spring Web, Spring Data JPA, Spring Security, Spring Cache
- H2 (dev), PostgreSQL (prod)
- Redis (caching of available-slot lookups)
- JWT (jjwt), BCrypt password hashing
- MapStruct + Lombok, springdoc-openapi (Swagger UI)
- JUnit 5 + Mockito, Spring Boot Test / MockMvc
- Docker + docker-compose

## Run locally (dev profile — H2 + local Redis)

```bash
# needs a Redis instance reachable at localhost:6379 (or set REDIS_HOST/REDIS_PORT)
docker run -d -p 6379:6379 redis:7-alpine
mvn spring-boot:run
```

App starts on `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.
H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:parkingdb`).

On first boot, `DataSeeder` creates:
- `admin` / `admin123` (ROLE_ADMIN)
- `user` / `user123` (ROLE_USER)
- 15 sample slots (5 COMPACT, 5 REGULAR, 3 LARGE, 2 ELECTRIC)

## Run with Docker Compose (prod profile — Postgres + Redis)

```bash
docker compose up --build
```

Spins up the app, PostgreSQL, and Redis together. App on `http://localhost:8080`.

## Run tests

```bash
mvn test
```

## API walkthrough

```bash
# 1. Log in (or register) to get a JWT
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"user123"}' | jq -r .token)

# 2. Check availability (public, no auth required)
curl http://localhost:8080/api/parking/available

# 3. Vehicle entry
curl -X POST http://localhost:8080/api/parking/entry \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"licensePlate":"ABC123","slotType":"COMPACT"}'

# 4. Vehicle exit (fee calculated on the way out)
curl -X POST http://localhost:8080/api/parking/exit/1 \
  -H "Authorization: Bearer $TOKEN"

# 5. Reserve a slot ahead of time
curl -X POST http://localhost:8080/api/parking/reserve \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"licensePlate":"ABC123","slotType":"REGULAR","reservedUntil":"2026-08-05T18:00:00"}'

# 6. Search (ADMIN only)
curl http://localhost:8080/api/parking/search?query=ABC \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# 7. History (paginated)
curl "http://localhost:8080/api/parking/history/ABC123?page=0&size=5" \
  -H "Authorization: Bearer $TOKEN"
```

## Design notes / hard parts

**Concurrency on slot assignment.** Two requests hitting `/entry` or
`/reserve` for the last free slot of a type at the same instant must not
both succeed. `ParkingSlotRepository.findAvailableForUpdate` takes a
`PESSIMISTIC_WRITE` lock on the candidate row(s) inside the `@Transactional`
service method, so the second transaction blocks until the first commits
(and then sees zero candidates → `409 Parking Full`). `ParkingSlot` also
carries `@Version` for optimistic locking as a second line of defense on any
update path that doesn't go through the locked query.

**Caching vs. correctness.** `/available` is cached (`@Cacheable`, 15s TTL)
because it's read far more than the slot state changes, and a short-staleness
window is an acceptable trade for load reduction. Every state-changing
operation (`entry`, `exit`, `reserve`, `cancel`) evicts the cache immediately
rather than trying to update it in place, which keeps the cache logic trivial
and avoids subtle bugs from partial cache updates racing with concurrent writes.

**Dynamic pricing** is isolated in `PricingService` as a pure function of
`(slotType, entryTime, exitTime)` — no DB or HTTP dependency — so it's cheap
to unit test exhaustively and easy to swap for a demand-based/surge model
later without touching `ParkingService`.

**RBAC** is enforced in two layers: coarse-grained URL rules in
`SecurityConfig` (e.g. `/api/parking/search` requires `ADMIN`) and
`@PreAuthorize` at the method level for defense in depth and clearer intent
at the call site.
