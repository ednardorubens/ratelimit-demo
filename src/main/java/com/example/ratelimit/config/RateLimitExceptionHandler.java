package com.example.ratelimit.config;

import com.example.ratelimit.dto.ErrorDetails;
import com.example.ratelimit.exception.RateLimitException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.OffsetDateTime;
import java.util.Optional;

@RestControllerAdvice
public class RateLimitExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<ErrorDetails> handleTooManyRequestsException(
            RateLimitException ex,
            WebRequest request) {
        var errorDetails = new ErrorDetails(
                getPath(request),
                ex.getStatus().value(),
                ex.getStatus().getReasonPhrase(),
                ex.getClass().getName(),
                ex.getMessage(),
                OffsetDateTime.now()
        );

        var headers = new LinkedMultiValueMap<String, String>();
        headers.add(HttpHeaders.RETRY_AFTER, ex.getRetryAfter());

        return new ResponseEntity<>(errorDetails, headers, ex.getStatus());
    }

    private String getPath(WebRequest request) {
        return Optional.ofNullable(request)
                .filter(ServletWebRequest.class::isInstance)
                .map(ServletWebRequest.class::cast)
                .map(ServletWebRequest::getRequest)
                .map(HttpServletRequest::getRequestURI)
                .orElse("");
    }

}
