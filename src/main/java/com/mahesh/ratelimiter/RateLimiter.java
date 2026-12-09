package com.mahesh.ratelimiter;

public interface RateLimiter {

    record Decision(boolean allowed, long remaining, long retryAfterSeconds) { }

    /** Takes one token from the bucket identified by {@code key}, if one is available. */
    Decision tryAcquire(String key);
}
