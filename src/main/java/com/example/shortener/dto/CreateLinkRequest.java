package com.example.shortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;

public record CreateLinkRequest(
        @NotBlank(message = "longUrl is required")
        @Size(max = 2048, message = "longUrl must be at most 2048 characters")
        String longUrl,
        @Size(min = 1, max = 32, message = "customAlias must be between 1 and 32 characters")
        String customAlias,
        Instant expiresAt,
        Integer redirectStatus,
        Map<String, Object> metadata
) {
}
