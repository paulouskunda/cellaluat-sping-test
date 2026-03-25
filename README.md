# Product API — Spring Boot 3

A production-ready RESTful API built with Spring Boot 3 demonstrating authentication, caching, rate limiting, async messaging, and distributed tracing.

---

## Architecture Overview

```
┌──────────────┐     JWT      ┌─────────────────────────────────────────────┐
│   Client     │─────────────▶│           Spring Boot 3 App                 │
└──────────────┘              │                                             │
                              │  ┌─────────────┐   ┌─────────────────────┐ │
                              │  │ RateLimit   │   │  JWT Auth Filter    │ │
                              │  │  Filter     │   │  (Bucket4j)         │ │
                              │  └──────┬──────┘   └──────────┬──────────┘ │
                              │         │                      │            │
                              │  ┌──────▼──────────────────────▼──────────┐ │
                              │  │          Controllers                   │ │
                              │  │  AuthController | ProductController    │ │
                              │  └──────────────────┬────────────────────┘ │
                              │                     │                       │
                              │  ┌──────────────────▼────────────────────┐ │
                              │  │      Service Layer (AOP Logging)      │ │
                              │  │     ProductServiceImpl / AuthService  │ │
                              │  └───┬────────────┬──────────────────────┘ │
                              │      │            │                         │
                              │  ┌───▼──┐   ┌────▼─────────────────────┐  │
                              │  │ JPA  │   │  ProductEventPublisher   │  │
                              │  │ Repo │   │  (async RabbitMQ publish)│  │
                              │  └───┬──┘   └────────────┬─────────────┘  │
                              └──────┼──────────────────-─┼────────────────┘
                                     │                    │
                          ┌──────────▼──┐        ┌───────▼──────────┐
                          │ PostgreSQL  │        │    RabbitMQ      │
                          │  (H2 dev)  │        │  product.exchange│
                          └─────────────┘        └──────────────────┘
                                                         │
                                               ┌─────────▼──────────┐
                                               │  ProductEvent      │
                                               │  Consumer          │
                                               └────────────────────┘
                          ┌─────────────┐
                          │    Redis    │ ← @Cacheable / @CacheEvict
                          └─────────────┘
```

---

## Tech Stack

| Concern            | Technology                          |
|--------------------|-------------------------------------|
| Framework          | Spring Boot 3.2                     |
| Language           | Java 17                             |
| Database           | H2 (dev) / PostgreSQL (prod)        |
| ORM                | Spring Data JPA / Hibernate         |
| Authentication     | Spring Security + JWT (jjwt 0.12)   |
| Caching            | Redis + Spring Cache (`@Cacheable`) |
| Rate Limiting      | Bucket4j (token-bucket algorithm)   |
| Message Queue      | RabbitMQ (topic exchange)           |
| Tracing            | Micrometer Tracing + Brave + Zipkin |
| AOP Logging        | Spring AOP aspect on service layer  |
| Validation         | Jakarta Bean Validation             |
| Boilerplate        | Lombok                              |
| Build              | Maven 3.9                           |
| Containerisation   | Docker + Docker Compose             |

---

## Quick Start

### Option A — H2 (zero dependencies, dev mode)

```bash
cd product-api
mvn spring-boot:run
```

- App: http://localhost:8080  
- H2 Console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:productdb`)

### Option B — Full stack with Docker Compose

```bash
docker-compose up -d
```

Services started:

| Service        | URL / Port                              |
|----------------|-----------------------------------------|
| Spring Boot    | http://localhost:8080                   |
| PostgreSQL     | localhost:5432                          |
| Redis          | localhost:6379                          |
| RabbitMQ       | http://localhost:15672 (guest / guest)  |
| Zipkin         | http://localhost:9411                   |

### Option C — App only with local infra

```bash
# Start infra only
docker-compose up -d postgres redis rabbitmq zipkin

# Run app against PostgreSQL profile
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

---

## Seeded Credentials

| Username | Password   | Role        |
|----------|------------|-------------|
| `admin`  | `admin123` | ADMIN, USER |
| `user`   | `user123`  | USER        |

---

## API Reference

### Authentication

#### POST /api/auth/login
```json
// Request
{ "username": "admin", "password": "admin123" }

// Response 200
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "<JWT>",
    "type": "Bearer",
    "username": "admin",
    "roles": ["ADMIN", "USER"]
  },
  "traceId": "...",
  "spanId": "..."
}
```

#### POST /api/auth/register
```json
// Request
{
  "username": "newuser",
  "email": "newuser@example.com",
  "password": "secret123",
  "roles": ["USER"]
}
```

---

### Products (all require `Authorization: Bearer <token>`)

| Method | Endpoint                  | Role  | Description              |
|--------|---------------------------|-------|--------------------------|
| GET    | /api/products             | USER+ | List all (paginated)     |
| GET    | /api/products/{id}        | USER+ | Get by ID (cached)       |
| GET    | /api/products/search      | USER+ | Filter/search products   |
| POST   | /api/products             | ADMIN | Create product           |
| PUT    | /api/products/{id}        | ADMIN | Update product           |
| DELETE | /api/products/{id}        | ADMIN | Soft-delete product      |

#### GET /api/products — Query params
```
?page=0&size=10&sortBy=name&direction=asc
```

#### GET /api/products/search — Query params
```
?name=laptop&category=Electronics&minPrice=100&maxPrice=2000&page=0&size=10
```

#### POST /api/products — Request body
```json
{
  "name": "Gaming Chair",
  "description": "Ergonomic gaming chair with lumbar support",
  "price": 299.99,
  "stockQuantity": 50,
  "category": "Furniture"
}
```

#### Example: full curl flow
```bash
# 1. Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' \
  | jq -r '.data.token')

# 2. Create product
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Chair","description":"Ergonomic chair","price":299.99,"stockQuantity":50,"category":"Furniture"}'

# 3. List products
curl http://localhost:8080/api/products \
  -H "Authorization: Bearer $TOKEN"

# 4. Update
curl -X PUT http://localhost:8080/api/products/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Chair Pro","description":"Updated","price":349.99,"stockQuantity":40,"category":"Furniture"}'

# 5. Delete
curl -X DELETE http://localhost:8080/api/products/1 \
  -H "Authorization: Bearer $TOKEN"
```

---

## Feature Details

### JWT Authentication
- Stateless — no sessions. Every request must carry `Authorization: Bearer <token>`.
- Tokens expire after 24h (configurable via `app.jwt.expiration-ms`).
- Role-based access: `ROLE_USER` (read) vs `ROLE_ADMIN` (write).

### Redis Caching
| Cache name      | Key pattern                          | TTL       |
|-----------------|--------------------------------------|-----------|
| `product`       | `{id}`                               | 30 min    |
| `products`      | `page-{n}-size-{s}`                  | 5 min     |
| `productList`   | (full eviction on write)             | 5 min     |

- `@Cacheable` on reads — cache-aside pattern.
- `@CacheEvict` / `@Caching` on writes — keeps cache consistent.

### Rate Limiting (Bucket4j)
- Token-bucket algorithm: 20 requests / 60 seconds per key.
- Key = authenticated username (if logged in) or client IP.
- Returns `429 Too Many Requests` with `X-Rate-Limit-Retry-After-Seconds` header.
- Configure via `app.rate-limit.*` properties.

### RabbitMQ Messaging
- Topic exchange: `product.exchange`
- Three queues: `product.created.queue`, `product.updated.queue`, `product.deleted.queue`
- Events are published **asynchronously** (`@Async`) after each CRUD mutation.
- Each `ProductEvent` carries `traceId` + `spanId` for cross-service correlation.

### Structured Logging & Tracing
- Spring AOP `LoggingAspect` wraps every service method with ENTER / EXIT / ERROR logs.
- Micrometer Tracing + Brave auto-injects `traceId` and `spanId` into MDC.
- Log pattern: `[app-name, traceId, spanId] LEVEL message`
- All API responses include `traceId` and `spanId` fields.
- Zipkin endpoint: `http://localhost:9411`

### Soft Delete
Products are never physically removed. `active = false` preserves the full audit trail. Inactive products are excluded from all queries and cache entries.

---

## Running Tests

```bash
# Unit + integration tests (uses H2 in-memory, no external services needed)
mvn test

# With coverage report
mvn test jacoco:report
open target/site/jacoco/index.html
```

---

## Configuration Reference

```properties
# JWT
app.jwt.secret=<64-char hex string>
app.jwt.expiration-ms=86400000        # 24h

# Rate Limiting
app.rate-limit.capacity=20
app.rate-limit.refill-tokens=20
app.rate-limit.refill-duration-seconds=60

# Redis
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.cache.redis.time-to-live=600000  # 10 min default

# RabbitMQ
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest

# Tracing
management.tracing.sampling.probability=1.0   # 100% in dev; use 0.1 in prod
```

---

## Project Structure

```
src/main/java/com/example/productapi/
├── ProductApiApplication.java
├── config/
│   ├── DataInitializer.java       # Seeds users & products on startup
│   ├── LoggingAspect.java         # AOP: ENTER/EXIT/ERROR + traceId logging
│   ├── RabbitMQConfig.java        # Exchange, queues, bindings, converter
│   ├── RateLimitConfig.java       # Bucket4j bucket registry
│   ├── RateLimitFilter.java       # Servlet filter: enforce per-key limits
│   ├── RedisConfig.java           # CacheManager + RedisTemplate setup
│   └── SecurityConfig.java        # JWT filter chain, RBAC rules
├── controller/
│   ├── AuthController.java        # POST /api/auth/login|register
│   └── ProductController.java     # GET|POST|PUT|DELETE /api/products
├── dto/
│   ├── ApiResponse.java           # Generic wrapper with traceId/spanId
│   ├── JwtResponse.java
│   ├── LoginRequest.java
│   ├── ProductEvent.java          # RabbitMQ message payload
│   ├── ProductRequest.java
│   ├── ProductResponse.java
│   └── RegisterRequest.java
├── entity/
│   ├── Product.java
│   └── User.java
├── exception/
│   ├── BadRequestException.java
│   ├── GlobalExceptionHandler.java
│   └── ProductNotFoundException.java
├── messaging/
│   ├── ProductEventConsumer.java  # RabbitMQ listeners
│   └── ProductEventPublisher.java # Async publish after CRUD
├── repository/
│   ├── ProductRepository.java
│   └── UserRepository.java
├── security/
│   ├── JwtAuthenticationFilter.java
│   ├── JwtUtils.java
│   └── UserDetailsServiceImpl.java
└── service/
    ├── AuthService.java
    ├── ProductService.java
    └── ProductServiceImpl.java    # Cache + messaging orchestration
```