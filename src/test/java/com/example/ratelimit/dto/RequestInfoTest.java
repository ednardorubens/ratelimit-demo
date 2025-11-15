package com.example.ratelimit.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestInfoTest {

    @Test
    void notBlockedInitially() {
        var info = RequestInfo.of(5, 3, 3);
        assertFalse(info.isBlocked(), "new RequestInfo should not be blocked");
        assertEquals(0l, info.getRetryAfterSeconds(), "retry after should be non-positive when not blocked");
    }

    @Test
    void blocksAfterExceedingMaxRequests() {
        var info = RequestInfo.of(2, 1, 1);

        // first check increments counters but should not yet exceed max
        assertFalse(info.isBlocked(), "first call should not block");

        // second check will increment counters past the max and cause a block
        assertTrue(info.isBlocked(), "second call should trigger blocking");

        long retry = info.getRetryAfterSeconds();
        assertTrue(retry >= 0 && retry <= 2, "retry-after should be within the block duration (0..2 seconds)");

        // still blocked immediately afterwards
        assertTrue(info.isBlocked(), "should remain blocked while block period has not elapsed");
    }

    @Test
    void decrementAccessAllowsFurtherRequests() {
        // set maxConcurrentRequests to 1 so the first isBlocked increments to 1 but does not block
        var info = RequestInfo.of(5, 100, 1);

        assertFalse(info.isBlocked(), "first call should not block (concurrent=1)");
        info.decrementAccess(); // bring concurrent back to 0
        assertFalse(info.isBlocked(), "after decrement, another call should not block (concurrent reset to 1)");
    }

}