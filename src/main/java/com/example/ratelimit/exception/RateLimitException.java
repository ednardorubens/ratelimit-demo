package com.example.ratelimit.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

public class RateLimitException extends RuntimeException {

    @Getter
    private final HttpStatus status;

    @Getter
    private final String retryAfter;

    public RateLimitException(long retryAfter, String errorMessage) {
        super(errorMessage);
        this.retryAfter = String.valueOf(retryAfter);
        this.status = HttpStatus.SERVICE_UNAVAILABLE;
    }

}
