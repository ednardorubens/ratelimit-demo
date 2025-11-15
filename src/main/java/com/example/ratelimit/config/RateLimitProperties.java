package com.example.ratelimit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties("ratelimit")
public record RateLimitProperties(Map<String, Endpoint> endpoints) {
    public record Endpoint(
            String method,
            String pathPattern,
            Integer blockDurationSeconds,
            Integer maxBlockRequests,
            Integer maxConcurrentRequests
    ) {}
}
