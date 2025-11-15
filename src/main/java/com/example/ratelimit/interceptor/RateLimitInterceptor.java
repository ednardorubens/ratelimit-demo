package com.example.ratelimit.interceptor;

import com.example.ratelimit.config.RateLimitProperties;
import com.example.ratelimit.config.RateLimitProperties.Endpoint;
import com.example.ratelimit.exception.RateLimitException;
import com.example.ratelimit.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final PathMatcher pathMatcher = new AntPathMatcher();

    private final RateLimitService rateLimitService;
    private final RateLimitProperties rateLimitProperties;

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest req,
            @NonNull HttpServletResponse res,
            @NonNull Object handler) throws Exception {
        getEndpoint(req).ifPresent(endpoint -> isBlocked(req, endpoint));
        return true;
    }

    private void isBlocked(HttpServletRequest req, Endpoint endpoint) {
        var key = key(req);
        if (rateLimitService.isBlocked(key, endpoint)) {
            var retryAfter = rateLimitService.getRetryAfterSeconds(key);
            var errorMessage = "Rate limit exceeded for request %S:%s. Retry after %d seconds.".formatted(
                    req.getMethod(), req.getRequestURI(), retryAfter);
            log.error(errorMessage);
            throw new RateLimitException(retryAfter, errorMessage);
        }
    }

    @Override
    public void afterCompletion(
            @NonNull HttpServletRequest req,
            @NonNull HttpServletResponse res,
            @NonNull Object handler,
            @Nullable Exception ex) {
        rateLimitService.release(key(req));
    }

    private String extractClientIp(HttpServletRequest req) {
        var xff = req.getHeader("X-Forwarded-For");
        return Optional.ofNullable(xff)
                .filter(StringUtils::isNotBlank)
                .map(x -> StringUtils.split(x, ","))
                .filter(ObjectUtils::isNotEmpty)
                .map(arr -> arr[0])
                .map(StringUtils::trimToNull)
                .orElse(StringUtils.firstNonBlank(req.getRemoteAddr(), "ANONYMOUS"));
    }

    private String getSessionId(HttpServletRequest req) {
        return Optional.ofNullable(req.getSession(false))
                .map(HttpSession::getId)
                .orElse("NO_SESSION_ID");
    }

    private String key(HttpServletRequest req) {
        return "%S:%S:%S -> %S:%s".formatted(
            StringUtils.firstNonBlank(extractClientIp(req), "UNKNOWN"),
            StringUtils.firstNonBlank(req.getRemoteUser(), "ANONYMOUS"),
            StringUtils.firstNonBlank(getSessionId(req), "NO_SESSION"),
            req.getMethod(),
            req.getRequestURI()
        );
    }

    private Optional<Endpoint> getEndpoint(HttpServletRequest req) {
        return rateLimitProperties
                .endpoints()
                .values()
                .stream()
                .filter(endpoint -> req.getMethod().equalsIgnoreCase(endpoint.method()))
                .filter(endpoint -> pathMatcher.match(endpoint.pathPattern(), req.getRequestURI()))
                .findFirst();
    }

    public List<String> getPathPatterns() {
        return rateLimitProperties
                .endpoints()
                .values()
                .stream()
                .map(RateLimitProperties.Endpoint::pathPattern)
                .toList();
    }

}
