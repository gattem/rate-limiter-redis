# Distributed Rate Limiter (Spring Boot + Redis)

A token-bucket rate limiter for REST APIs. Each client (by `X-API-Key`, or IP address) gets a bucket of tokens; every request takes one, and tokens refill at a steady rate. When the bucket is empty the API answers **429 Too Many Requests** with a `Retry-After` header.

```
request ─► RateLimitInterceptor ─► RateLimiter.tryAcquire(client)
                                     ├── Redis backend: Lua script (atomic refill + take), shared by all instances
                                     └── Memory backend: ConcurrentHashMap, single instance
           allowed ─► controller      blocked ─► 429 + Retry-After
```

## Design points
- **Token bucket:** allows short bursts (`capacity`) while enforcing an average rate (`refill-per-second`).
- **Atomic in Redis:** the read-refill-take-write step runs in one Lua script, so two app instances can't both spend the last token.
- **Self-cleaning keys:** each bucket key expires once it would be full again.
- **Pluggable backend:** `ratelimit.backend=redis|memory` behind one `RateLimiter` interface.
- **Testable time:** the limiter takes a `Clock`, so tests move time forward without `sleep`.

## Run
```bash
docker compose up -d     # Redis on :6379
mvn spring-boot:run
for i in $(seq 1 15); do curl -s -o /dev/null -w "%{http_code}\n" -H "X-API-Key: demo" localhost:8080/api/hello; done
# first 10 -> 200, then 429 until tokens refill (2 per second)
```
Without Redis: `RATELIMIT_BACKEND=memory mvn spring-boot:run`

## Tests
```bash
mvn test
```

## Tech
Java 17 · Spring Boot 3 · Spring Data Redis · Lua · JUnit 5 · MockMvc · Docker
