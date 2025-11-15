package com.example.ratelimit.dto;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.math.NumberUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

@RequiredArgsConstructor(staticName = "of")
public class RequestInfo {

    private Instant blockedUntil = Instant.EPOCH;
    private final AtomicInteger countBlockRequests = new AtomicInteger(0);
    private final AtomicInteger countConcurrentRequests = new AtomicInteger(0);

    private final Integer maxBlockRequests;
    private final Integer maxConcurrentRequests;
    private final Integer blockDurationSeconds;

    public void decrementAccess() {
        this.countConcurrentRequests.decrementAndGet();
    }

    public boolean isBlocked() {
        checkAndChangeBlockedUntil(this.countBlockRequests, this.maxBlockRequests);
        checkAndChangeBlockedUntil(this.countConcurrentRequests, this.maxConcurrentRequests);
        return Instant.now().isBefore(blockedUntil);
    }

    private void checkAndChangeBlockedUntil(AtomicInteger currentRequest, Integer maxRequests) {
        if (Objects.nonNull(maxRequests) && currentRequest.incrementAndGet() > maxRequests) {
            currentRequest.set(0);
            this.blockedUntil = Instant.now().plusSeconds(this.blockDurationSeconds);
        }
    }

    public long getRetryAfterSeconds() {
        var now = Instant.now();
        long untilSeconds = now.until(this.blockedUntil, ChronoUnit.SECONDS);
        return NumberUtils.max(untilSeconds, 0l);
    }

}