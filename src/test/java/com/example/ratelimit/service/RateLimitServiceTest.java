package com.example.ratelimit.service;

import com.example.ratelimit.config.RateLimitProperties.Endpoint;
import com.example.ratelimit.dto.RequestInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    Cache rateLimitCache;

    @Mock
    RequestInfo requestInfo;

    @InjectMocks
    RateLimitService rateLimitService;

    private final Endpoint endpoint = new Endpoint("GET", "/name", 30, 30, 3);

    @Test
    void isBlockedWhenNotBlockedReturnsFalseAndIncrementsAccess() {
        var key = "user-1";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);
        when(requestInfo.isBlocked()).thenReturn(false);

        var blocked = rateLimitService.isBlocked(key, endpoint);

        assertFalse(blocked);
        verify(requestInfo).isBlocked();
        verify(rateLimitCache).putIfAbsent(eq(key), any());
    }

    @Test
    void isBlockedWhenBlockedReturnsTrueAndIncrementsAccess() {
        var key = "user-2";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);
        when(requestInfo.isBlocked()).thenReturn(true);

        var blocked = rateLimitService.isBlocked(key, endpoint);

        assertTrue(blocked);
        verify(requestInfo).isBlocked();
        verify(rateLimitCache).putIfAbsent(eq(key), any());
    }

    @Test
    void releaseWhenRequestInfoPresentCallsDecrementAccess() {
        var key = "user-3";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);

        rateLimitService.release(key);

        verify(requestInfo).decrementAccess();
    }

    @Test
    void releaseWhenRequestInfoAbsentDoesNothing() {
        var key = "user-4";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(null);

        rateLimitService.release(key);

        verifyNoInteractions(requestInfo);
    }

    @Test
    void getRetryAfterSecondsWhenBlockedReturnsRetrySeconds() {
        var key = "user-5";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);
        when(requestInfo.isBlocked()).thenReturn(true);
        when(requestInfo.getRetryAfterSeconds()).thenReturn(15L);

        long retry = rateLimitService.getRetryAfterSeconds(key);

        assertEquals(15L, retry);
        verify(requestInfo).isBlocked();
        verify(requestInfo).getRetryAfterSeconds();
    }

    @Test
    void getRetryAfterSecondsWhenNotBlockedReturnsZero() {
        var key = "user-6";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);
        when(requestInfo.isBlocked()).thenReturn(false);

        long retry = rateLimitService.getRetryAfterSeconds(key);

        assertEquals(0L, retry);
        verify(requestInfo).isBlocked();
        verify(requestInfo, never()).getRetryAfterSeconds();
    }

    @Test
    void isBlockedInvokesPropertiesWhenCreatingRequestInfo() {
        var key = "user-7";
        when(rateLimitCache.get(key, RequestInfo.class)).thenReturn(requestInfo);
        when(requestInfo.isBlocked()).thenReturn(false);

        rateLimitService.isBlocked(key, endpoint);

        verify(rateLimitCache).putIfAbsent(eq(key), any());
    }

}