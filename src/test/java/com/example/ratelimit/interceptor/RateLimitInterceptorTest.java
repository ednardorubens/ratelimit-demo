package com.example.ratelimit.interceptor;

import com.example.ratelimit.config.RateLimitProperties;
import com.example.ratelimit.config.RateLimitProperties.Endpoint;
import com.example.ratelimit.exception.RateLimitException;
import com.example.ratelimit.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitInterceptorTest {

    @Mock
    RateLimitProperties rateLimitProperties;

    @Mock
    private RateLimitService rateLimitService;

    @Mock
    private HttpServletRequest req;

    @Mock
    private HttpServletResponse res;

    @Mock
    private HttpSession session;

    @InjectMocks
    private RateLimitInterceptor interceptor;

    private final Endpoint endpoint = new Endpoint("GET", "/name", 30, 30, 3);

    @BeforeEach
    void setup() {
        clearInvocations(rateLimitService, req, res, session);
        when(rateLimitProperties.endpoints()).thenReturn(Map.of("name-endpoint", endpoint));
    }

    @Test
    void preHandleNotBlockedReturnsTrueAndDoesNotSendError() throws Exception {
        when(req.getMethod()).thenReturn(endpoint.method());
        when(req.getRequestURI()).thenReturn(endpoint.pathPattern());
        when(rateLimitService.isBlocked(anyString(), any(Endpoint.class))).thenReturn(false);

        boolean result = interceptor.preHandle(req, res, new Object());

        assertTrue(result);
        verify(rateLimitService).isBlocked(anyString(), any(Endpoint.class));
        verify(rateLimitService, never()).getRetryAfterSeconds(anyString());
        verify(res, never()).setHeader(anyString(), anyString());
        verify(res, never()).sendError(anyInt(), anyString());
    }

    @Test
    void preHandleBlockedSetsRetryAfterSendsErrorAndReturnsFalse() {
        var remoteAddr = "127.0.0.1";
        var remoteUser = "john";
        var sessionId = "s1";

        when(req.getRemoteAddr()).thenReturn(remoteAddr);
        when(req.getRemoteUser()).thenReturn(remoteUser);
        when(req.getSession(false)).thenReturn(session);
        when(session.getId()).thenReturn(sessionId);
         when(req.getMethod()).thenReturn(endpoint.method());
        when(req.getRequestURI()).thenReturn(endpoint.pathPattern());

        var expectedKey = "%S:%S:%S -> %S:%s".formatted(
                StringUtils.firstNonBlank(remoteAddr, "UNKNOWN"),
                StringUtils.firstNonBlank(remoteUser, "ANONYMOUS"),
                StringUtils.firstNonBlank(sessionId, "NO_SESSION"),
                endpoint.method(),
                endpoint.pathPattern());

        when(req.getHeader("X-Forwarded-For")).thenReturn(remoteAddr);
        when(rateLimitService.isBlocked(expectedKey, endpoint)).thenReturn(true);
        when(rateLimitService.getRetryAfterSeconds(expectedKey)).thenReturn(42l);

        RateLimitException ex = assertThrows(RateLimitException.class, () -> interceptor.preHandle(req, res, new Object()));
        var expectedMessage = "Rate limit exceeded for request %S:%s. Retry after %d seconds.".formatted(endpoint.method(), endpoint.pathPattern(), 42);

        verify(rateLimitService).isBlocked(expectedKey, endpoint);
        verify(rateLimitService).getRetryAfterSeconds(expectedKey);

        assertEquals("42", ex.getRetryAfter());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals(expectedMessage, ex.getMessage());
    }

}