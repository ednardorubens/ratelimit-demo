package com.example.ratelimit.service;

import com.example.ratelimit.config.RateLimitProperties.Endpoint;
import com.example.ratelimit.dto.RequestInfo;
import lombok.RequiredArgsConstructor;
import lombok.Synchronized;
import org.springframework.cache.Cache;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final Cache rateLimitCache;

    @Synchronized
    public boolean isBlocked(String key, Endpoint endpoint) {
        return getRequestInfo(key, endpoint).isBlocked();
    }

    @NonNull
    @SuppressWarnings("java:S2637")
    private RequestInfo getRequestInfo(String key, Endpoint endpoint) {
        rateLimitCache.putIfAbsent(key, RequestInfo.of(
            endpoint.maxBlockRequests(),
            endpoint.maxConcurrentRequests(),
            endpoint.blockDurationSeconds()
        ));
        return rateLimitCache.get(key, RequestInfo.class);
    }

    @Synchronized
    public void release(String key) {
        var requestInfo = rateLimitCache.get(key, RequestInfo.class);
        Optional.ofNullable(requestInfo).ifPresent(RequestInfo::decrementAccess);
    }

    public long getRetryAfterSeconds(String key) {
        var requestInfo = rateLimitCache.get(key, RequestInfo.class);
        return Optional.ofNullable(requestInfo)
                .filter(RequestInfo::isBlocked)
                .map(RequestInfo::getRetryAfterSeconds)
                .orElse(0L);
    }

}
