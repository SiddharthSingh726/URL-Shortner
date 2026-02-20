package com.example.shortener.dto;

import java.time.Instant;
import java.util.Map;

public record UpdateLinkRequest(
        Instant expiresAt,
        Boolean disabled,
        Integer redirectStatus,
        Map<String, Object> metadata
) {
}
