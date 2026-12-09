package com.mahesh.ratelimiter;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

/** Token bucket kept in local memory. Thread-safe per key; fine for a single instance. */
public class InMemoryTokenBucketRateLimiter implements RateLimiter {
    private final long capacity;
    private final double refillPerSecond;
    private final Clock clock;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    private static final class Bucket {
        double tokens;
        long lastRefillMillis;

        Bucket(double tokens, long now) {
            this.tokens = tokens;
            this.lastRefillMillis = now;
        }
    }

    public InMemoryTokenBucketRateLimiter(long capacity, double refillPerSecond, Clock clock) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.clock = clock;
    }

    @Override
    public Decision tryAcquire(String key) {
        long now = clock.millis();
        Bucket b = buckets.computeIfAbsent(key, k -> new Bucket(capacity, now));
        synchronized (b) {
            double elapsedSeconds = (now - b.lastRefillMillis) / 1000.0;
            b.tokens = Math.min(capacity, b.tokens + elapsedSeconds * refillPerSecond);
            b.lastRefillMillis = now;
            if (b.tokens >= 1) {
                b.tokens -= 1;
                return new Decision(true, (long) Math.floor(b.tokens), 0);
            }
            long retryAfter = (long) Math.ceil((1 - b.tokens) / refillPerSecond);
            return new Decision(false, 0, Math.max(1, retryAfter));
        }
    }
}
