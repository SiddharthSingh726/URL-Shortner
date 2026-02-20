package com.example.shortener.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;
    private final Map<String, WindowCounter> inMemoryCounters = new ConcurrentHashMap<>();

    public RateLimitService(ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
    }

    public RateLimitDecision consume(String bucket, String clientId, int limit, Duration window) {
        Instant now = Instant.now();
        long windowSeconds = Math.max(window.getSeconds(), 1L);
        long windowId = now.getEpochSecond() / windowSeconds;
        long retryAfter = ((windowId + 1) * windowSeconds) - now.getEpochSecond();
        String key = "ratelimit:" + bucket + ":" + clientId + ":" + windowId;

        if (redisTemplate != null) {
            try {
                Long value = redisTemplate.opsForValue().increment(key);
                if (value != null && value == 1L) {
                    redisTemplate.expire(key, window.plusSeconds(2));
                }
                long count = value == null ? 0L : value;
                return new RateLimitDecision(count <= limit, Math.max(retryAfter, 1L));
            } catch (Exception ignored) {
                // fall through to local in-memory behavior
            }
        }

        WindowCounter counter = inMemoryCounters.computeIfAbsent(key, unused -> new WindowCounter(windowId));
        long count = counter.count.incrementAndGet();
        return new RateLimitDecision(count <= limit, Math.max(retryAfter, 1L));
    }

    public record RateLimitDecision(boolean allowed, long retryAfterSeconds) {
    }

    private static final class WindowCounter {
        private final long windowId;
        private final AtomicLong count = new AtomicLong();

        private WindowCounter(long windowId) {
            this.windowId = windowId;
        }
    }
}
