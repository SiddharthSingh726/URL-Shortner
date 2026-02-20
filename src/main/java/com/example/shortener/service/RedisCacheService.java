package com.example.shortener.service;

import com.example.shortener.model.Link;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisCacheService {

    private static final String URL_PREFIX = "url:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisCacheService(ObjectProvider<StringRedisTemplate> redisTemplateProvider, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.objectMapper = objectMapper;
    }

    public Optional<CachedLink> get(String code) {
        if (redisTemplate == null) {
            return Optional.empty();
        }
        try {
            String raw = redisTemplate.opsForValue().get(key(code));
            if (raw == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(objectMapper.readValue(raw, CachedLink.class));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    public void put(Link link, Duration defaultTtl, Instant now) {
        if (redisTemplate == null) {
            return;
        }
        Duration ttl = computeTtl(link, defaultTtl, now);
        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }

        try {
            CachedLink cached = new CachedLink(
                    link.getId(),
                    link.getLongUrl(),
                    link.getExpiresAt(),
                    link.getDisabledAt(),
                    link.getRedirectStatus()
            );
            String raw = objectMapper.writeValueAsString(cached);
            redisTemplate.opsForValue().set(key(link.getCode()), raw, ttl);
        } catch (Exception ignored) {
            // cache write is best effort
        }
    }

    public void evict(String code) {
        if (redisTemplate == null) {
            return;
        }
        try {
            redisTemplate.delete(key(code));
        } catch (Exception ignored) {
            // cache invalidation is best effort
        }
    }

    private Duration computeTtl(Link link, Duration defaultTtl, Instant now) {
        if (link.getExpiresAt() == null) {
            return defaultTtl;
        }
        if (!link.getExpiresAt().isAfter(now)) {
            return Duration.ZERO;
        }
        Duration untilExpiry = Duration.between(now, link.getExpiresAt());
        return untilExpiry.compareTo(defaultTtl) < 0 ? untilExpiry : defaultTtl;
    }

    private String key(String code) {
        return URL_PREFIX + code;
    }

    public record CachedLink(
            Long linkId,
            String longUrl,
            Instant expiresAt,
            Instant disabledAt,
            int redirectStatus
    ) {
    }
}
