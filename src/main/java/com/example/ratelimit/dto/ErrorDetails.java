package com.example.ratelimit.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.time.OffsetDateTime;

@JsonPropertyOrder({
        "path",
        "status",
        "error",
        "exception",
        "message",
        "timestamp"
})
public record ErrorDetails(
        String path,
        int status,
        String error,
        String exception,
        String message,
        OffsetDateTime timestamp) {
}