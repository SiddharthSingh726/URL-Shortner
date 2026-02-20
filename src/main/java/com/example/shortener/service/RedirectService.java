package com.example.shortener.service;

import com.example.shortener.config.ShortenerProperties;
import com.example.shortener.exception.NotFoundException;
import com.example.shortener.model.Link;
import com.example.shortener.repository.LinkRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class RedirectService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_-]{0,31}$");

    private final LinkRepository linkRepository;
    private final RedisCacheService cacheService;
    private final AnalyticsService analyticsService;
    private final ShortenerProperties properties;
    private final Clock clock;

    public RedirectService(
            LinkRepository linkRepository,
            RedisCacheService cacheService,
            AnalyticsService analyticsService,
            ShortenerProperties properties,
            Clock clock
    ) {
        this.linkRepository = linkRepository;
        this.cacheService = cacheService;
        this.analyticsService = analyticsService;
        this.properties = properties;
        this.clock = clock;
    }

    public RedirectResolution resolve(String code) {
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new NotFoundException("Link not found");
        }

        Instant now = Instant.now(clock);
        Optional<RedisCacheService.CachedLink> cached = cacheService.get(code);
        if (cached.isPresent()) {
            RedisCacheService.CachedLink value = cached.get();
            if (isInactive(value.expiresAt(), value.disabledAt(), now)) {
                throw new NotFoundException("Link not found");
            }
            analyticsService.recordClick(value.linkId());
            return new RedirectResolution(value.longUrl(), value.redirectStatus());
        }

        Link link = linkRepository.findByCode(code).orElseThrow(() -> new NotFoundException("Link not found"));
        if (isInactive(link.getExpiresAt(), link.getDisabledAt(), now)) {
            throw new NotFoundException("Link not found");
        }

        cacheService.put(link, properties.getCacheTtl(), now);
        analyticsService.recordClick(link.getId());
        return new RedirectResolution(link.getLongUrl(), link.getRedirectStatus());
    }

    private boolean isInactive(Instant expiresAt, Instant disabledAt, Instant now) {
        return disabledAt != null || (expiresAt != null && !expiresAt.isAfter(now));
    }

    public record RedirectResolution(String longUrl, int redirectStatus) {
    }
}
