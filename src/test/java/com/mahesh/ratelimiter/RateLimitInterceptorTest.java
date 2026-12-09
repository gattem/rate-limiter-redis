package com.mahesh.ratelimiter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RateLimitInterceptorTest {

    @Test
    void returns429WithRetryAfterWhenLimitIsHit() throws Exception {
        var limiter = new InMemoryTokenBucketRateLimiter(2, 1, new InMemoryTokenBucketRateLimiterTest.MutableClock());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new DemoController())
                .addInterceptors(new RateLimitInterceptor(limiter)).build();

        mvc.perform(get("/api/hello").header("X-API-Key", "k1")).andExpect(status().isOk());
        mvc.perform(get("/api/hello").header("X-API-Key", "k1")).andExpect(status().isOk());
        mvc.perform(get("/api/hello").header("X-API-Key", "k1"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "1"));
        mvc.perform(get("/api/hello").header("X-API-Key", "k2")).andExpect(status().isOk());
    }
}
