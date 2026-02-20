package com.example.shortener.service;

import com.example.shortener.config.ShortenerProperties;
import com.example.shortener.repository.LinkStatsRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final String KEY_PREFIX = "stats:pending:";

    private final LinkStatsRepository linkStatsRepository;
    private final StringRedisTemplate redisTemplate;
    private final Clock clock;
    private final ShortenerProperties properties;

    public AnalyticsService(
            LinkStatsRepository linkStatsRepository,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            Clock clock,
            ShortenerProperties properties
    ) {
        this.linkStatsRepository = linkStatsRepository;
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.clock = clock;
        this.properties = properties;
    }

    @Async
    public void recordClick(Long linkId) {
        Instant now = Instant.now(clock);
        if (redisTemplate != null) {
            try {
                String key = pendingKey(linkId);
                redisTemplate.opsForHash().increment(key, "count", 1L);
                redisTemplate.opsForHash().put(key, "last", Long.toString(now.toEpochMilli()));
                redisTemplate.expire(key, properties.getAnalyticsFlushInterval().multipliedBy(10));
                return;
            } catch (Exception ignored) {
                // fall through to DB update
            }
        }
        linkStatsRepository.addClicks(linkId, 1L, now);
    }

    @Scheduled(fixedDelayString = "${shortener.analytics-flush-interval-ms:30000}")
    @Transactional
    public void flushPending() {
        if (redisTemplate == null) {
            return;
        }
        Set<String> keys;
        try {
            keys = redisTemplate.keys(KEY_PREFIX + "*");
        } catch (Exception ignored) {
            return;
        }
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {
            try {
                Object rawCount = redisTemplate.opsForHash().get(key, "count");
                Object rawLast = redisTemplate.opsForHash().get(key, "last");
                long count = rawCount == null ? 0L : Long.parseLong(rawCount.toString());
                long epochMs = rawLast == null ? 0L : Long.parseLong(rawLast.toString());
                if (count <= 0L) {
                    redisTemplate.delete(key);
                    continue;
                }
                Long linkId = parseLinkId(key);
                if (linkId == null) {
                    redisTemplate.delete(key);
                    continue;
                }
                Instant lastClickedAt = epochMs <= 0L ? Instant.now(clock) : Instant.ofEpochMilli(epochMs);
                linkStatsRepository.addClicks(linkId, count, lastClickedAt);
                redisTemplate.delete(key);
            } catch (Exception ignored) {
                // continue flushing best-effort
            }
        }
    }

    private String pendingKey(Long linkId) {
        return KEY_PREFIX + linkId;
    }

    private Long parseLinkId(String key) {
        if (!key.startsWith(KEY_PREFIX)) {
            return null;
        }
        String rawId = key.substring(KEY_PREFIX.length());
        try {
            return Long.parseLong(rawId);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
