package com.mahesh.ratelimiter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class InMemoryTokenBucketRateLimiterTest {

    /** A clock the test can move forward by hand. */
    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void allowsBurstUpToCapacityThenBlocks() {
        var limiter = new InMemoryTokenBucketRateLimiter(5, 1, new MutableClock());
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.tryAcquire("c1").allowed()).isTrue();
        }
        var blocked = limiter.tryAcquire("c1");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterSeconds()).isEqualTo(1);
    }

    @Test
    void refillsOverTime() {
        var clock = new MutableClock();
        var limiter = new InMemoryTokenBucketRateLimiter(2, 2, clock);
        limiter.tryAcquire("c1");
        limiter.tryAcquire("c1");
        assertThat(limiter.tryAcquire("c1").allowed()).isFalse();
        clock.advance(Duration.ofMillis(500)); // 0.5 s x 2 tokens/s = 1 token
        assertThat(limiter.tryAcquire("c1").allowed()).isTrue();
    }

    @Test
    void clientsHaveSeparateBuckets() {
        var limiter = new InMemoryTokenBucketRateLimiter(1, 1, new MutableClock());
        assertThat(limiter.tryAcquire("a").allowed()).isTrue();
        assertThat(limiter.tryAcquire("b").allowed()).isTrue();
        assertThat(limiter.tryAcquire("a").allowed()).isFalse();
    }
}
