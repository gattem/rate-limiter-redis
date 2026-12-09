package com.mahesh.ratelimiter;

import java.time.Clock;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Token bucket stored in Redis. The refill + take step runs as one Lua script, so it is atomic
 * even when many app instances hit the same key at the same time.
 */
public class RedisTokenBucketRateLimiter implements RateLimiter {
    private final StringRedisTemplate redis;
    private final long capacity;
    private final double refillPerSecond;
    private final Clock clock;
    private final DefaultRedisScript<List> script;

    public RedisTokenBucketRateLimiter(StringRedisTemplate redis, long capacity, double refillPerSecond, Clock clock) {
        this.redis = redis;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.clock = clock;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.script.setResultType(List.class);
    }

    @Override
    public Decision tryAcquire(String key) {
        List<?> result = redis.execute(script, List.of("ratelimit:" + key),
                String.valueOf(capacity), String.valueOf(refillPerSecond), String.valueOf(clock.millis()));
        boolean allowed = ((Number) result.get(0)).longValue() == 1;
        long remaining = ((Number) result.get(1)).longValue();
        long retryAfter = allowed ? 0 : Math.max(1, (long) Math.ceil(1 / refillPerSecond));
        return new Decision(allowed, remaining, retryAfter);
    }
}
