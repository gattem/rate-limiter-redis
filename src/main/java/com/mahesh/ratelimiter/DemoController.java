package com.mahesh.ratelimiter;

import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {
    @GetMapping("/api/hello")
    public Map<String, Object> hello() {
        return Map.of("message", "hello", "time", Instant.now().toString());
    }
}
