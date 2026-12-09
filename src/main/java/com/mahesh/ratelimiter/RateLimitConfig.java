package com.mahesh.ratelimiter;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RateLimitConfig implements WebMvcConfigurer {
    private final RateLimitProperties props;
    private final StringRedisTemplate redis;

    public RateLimitConfig(RateLimitProperties props, StringRedisTemplate redis) {
        this.props = props;
        this.redis = redis;
    }

    @Bean
    RateLimiter rateLimiter() {
        Clock clock = Clock.systemUTC();
        if ("memory".equalsIgnoreCase(props.backend())) {
            return new InMemoryTokenBucketRateLimiter(props.capacity(), props.refillPerSecond(), clock);
        }
        return new RedisTokenBucketRateLimiter(redis, props.capacity(), props.refillPerSecond(), clock);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RateLimitInterceptor(rateLimiter())).addPathPatterns("/api/**");
    }
}
