package com.mahesh.ratelimiter;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param backend         "redis" (shared across instances) or "memory" (single instance)
 * @param capacity        maximum burst size (tokens in a full bucket)
 * @param refillPerSecond tokens added back per second (steady request rate)
 */
@ConfigurationProperties(prefix = "ratelimit")
public record RateLimitProperties(String backend, long capacity, double refillPerSecond) {
}
