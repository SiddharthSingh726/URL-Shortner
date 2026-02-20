package com.example.shortener.dto;

import java.time.Instant;
import java.util.Map;

public record LinkResponse(
        String code,
        String shortUrl,
        String longUrl,
        Instant createdAt,
        Instant expiresAt,
        Integer redirectStatus,
        boolean isCustom,
        boolean disabled,
        Map<String, Object> metadata
) {
}
