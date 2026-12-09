package com.mahesh.ratelimiter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

/** Limits each client (API key, or IP when no key is sent) and answers 429 when the bucket is empty. */
public class RateLimitInterceptor implements HandlerInterceptor {
    private final RateLimiter limiter;

    public RateLimitInterceptor(RateLimiter limiter) {
        this.limiter = limiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        String apiKey = req.getHeader("X-API-Key");
        String client = apiKey != null && !apiKey.isBlank() ? "key:" + apiKey : "ip:" + req.getRemoteAddr();
        RateLimiter.Decision d = limiter.tryAcquire(client);
        res.setHeader("X-RateLimit-Remaining", String.valueOf(d.remaining()));
        if (d.allowed()) {
            return true;
        }
        res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setHeader("Retry-After", String.valueOf(d.retryAfterSeconds()));
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write("{\"error\":\"Too many requests\",\"retryAfterSeconds\":" + d.retryAfterSeconds() + "}");
        return false;
    }
}
