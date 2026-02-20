package com.example.shortener.service;

import com.example.shortener.config.ShortenerProperties;
import com.example.shortener.dto.CreateLinkRequest;
import com.example.shortener.dto.LinkResponse;
import com.example.shortener.dto.LinkStatsResponse;
import com.example.shortener.dto.UpdateLinkRequest;
import com.example.shortener.exception.BadRequestException;
import com.example.shortener.exception.ConflictException;
import com.example.shortener.exception.NotFoundException;
import com.example.shortener.model.IdempotencyKey;
import com.example.shortener.model.Link;
import com.example.shortener.model.LinkStats;
import com.example.shortener.repository.IdempotencyKeyRepository;
import com.example.shortener.repository.LinkRepository;
import com.example.shortener.repository.LinkStatsRepository;
import com.example.shortener.util.AliasValidator;
import com.example.shortener.util.UrlValidator;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class LinkService {

    private static final Set<Integer> ALLOWED_REDIRECT_STATUSES = Set.of(301, 302, 307, 308);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final LinkRepository linkRepository;
    private final LinkStatsRepository linkStatsRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final UrlValidator urlValidator;
    private final AliasValidator aliasValidator;
    private final CodeGenerator codeGenerator;
    private final RedisCacheService cacheService;
    private final ObjectMapper objectMapper;
    private final ShortenerProperties properties;
    private final Clock clock;

    public LinkService(
            LinkRepository linkRepository,
            LinkStatsRepository linkStatsRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            UrlValidator urlValidator,
            AliasValidator aliasValidator,
            CodeGenerator codeGenerator,
            RedisCacheService cacheService,
            ObjectMapper objectMapper,
            ShortenerProperties properties,
            Clock clock
    ) {
        this.linkRepository = linkRepository;
        this.linkStatsRepository = linkStatsRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.urlValidator = urlValidator;
        this.aliasValidator = aliasValidator;
        this.codeGenerator = codeGenerator;
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public Link create(CreateLinkRequest req, String createdBy, String idempotencyKey) {
        Instant now = Instant.now(clock);
        String longUrl = urlValidator.validateAndCanonicalize(req.longUrl());
        int redirectStatus = validateRedirectStatus(req.redirectStatus());
        Instant expiresAt = validateExpiration(req.expiresAt(), now);
        String metadataJson = writeMetadata(req.metadata());

        if (StringUtils.hasText(idempotencyKey)) {
            return createIdempotent(req, createdBy, idempotencyKey.trim(), longUrl, redirectStatus, expiresAt, metadataJson, now);
        }
        return createNewLink(req, createdBy, longUrl, redirectStatus, expiresAt, metadataJson, now);
    }

    @Transactional(readOnly = true)
    public Link getByCode(String code) {
        return linkRepository.findByCode(code).orElseThrow(() -> new NotFoundException("Link not found"));
    }

    @Transactional
    public Link update(String code, UpdateLinkRequest req) {
        Link link = getByCode(code);
        Instant now = Instant.now(clock);

        if (req.redirectStatus() != null) {
            link.setRedirectStatus(validateRedirectStatus(req.redirectStatus()));
        }
        if (req.expiresAt() != null) {
            link.setExpiresAt(validateExpiration(req.expiresAt(), now));
        }
        if (req.disabled() != null) {
            link.setDisabledAt(req.disabled() ? now : null);
        }
        if (req.metadata() != null) {
            link.setMetadataJson(writeMetadata(req.metadata()));
        }

        link = linkRepository.save(link);
        if (isInactive(link, now)) {
            cacheService.evict(link.getCode());
        } else {
            cacheService.put(link, properties.getCacheTtl(), now);
        }
        return link;
    }

    @Transactional(readOnly = true)
    public LinkStatsResponse getStats(String code) {
        Link link = getByCode(code);
        LinkStats stats = linkStatsRepository.findById(link.getId()).orElseGet(() -> {
            LinkStats empty = new LinkStats();
            empty.setLinkId(link.getId());
            empty.setClicksTotal(0L);
            empty.setLastClickedAt(null);
            return empty;
        });
        return new LinkStatsResponse(code, stats.getClicksTotal(), stats.getLastClickedAt(), List.of());
    }

    public LinkResponse toResponse(Link link) {
        return new LinkResponse(
                link.getCode(),
                buildShortUrl(link.getCode()),
                link.getLongUrl(),
                link.getCreatedAt(),
                link.getExpiresAt(),
                link.getRedirectStatus(),
                link.isCustom(),
                link.getDisabledAt() != null,
                readMetadata(link.getMetadataJson())
        );
    }

    private Link createIdempotent(
            CreateLinkRequest req,
            String createdBy,
            String idempotencyKey,
            String longUrl,
            int redirectStatus,
            Instant expiresAt,
            String metadataJson,
            Instant now
    ) {
        if (idempotencyKey.length() > 128) {
            throw new BadRequestException("Idempotency-Key must be at most 128 characters");
        }

        String requestHash = hashRequest(longUrl, req.customAlias(), expiresAt, redirectStatus, metadataJson);
        IdempotencyKey token = idempotencyKeyRepository.findById(idempotencyKey).orElse(null);
        if (token != null) {
            return resolveExistingIdempotentRequest(token, requestHash);
        }

        IdempotencyKey newToken = new IdempotencyKey();
        newToken.setIdempotencyKey(idempotencyKey);
        newToken.setRequestHash(requestHash);
        newToken.setCreatedAt(now);
        newToken.setLinkId(null);
        try {
            idempotencyKeyRepository.saveAndFlush(newToken);
        } catch (DataIntegrityViolationException ex) {
            IdempotencyKey existing = idempotencyKeyRepository.findById(idempotencyKey)
                    .orElseThrow(() -> new ConflictException("Idempotency key conflict"));
            return resolveExistingIdempotentRequest(existing, requestHash);
        }

        Link created = createNewLink(req, createdBy, longUrl, redirectStatus, expiresAt, metadataJson, now);
        newToken.setLinkId(created.getId());
        idempotencyKeyRepository.save(newToken);
        return created;
    }

    private Link resolveExistingIdempotentRequest(IdempotencyKey token, String requestHash) {
        if (!Objects.equals(token.getRequestHash(), requestHash)) {
            throw new ConflictException("Idempotency-Key has already been used for a different request");
        }
        if (token.getLinkId() == null) {
            throw new ConflictException("Idempotent request is currently processing, retry shortly");
        }
        return linkRepository.findById(token.getLinkId())
                .orElseThrow(() -> new ConflictException("Idempotency key points to missing link"));
    }

    private Link createNewLink(
            CreateLinkRequest req,
            String createdBy,
            String longUrl,
            int redirectStatus,
            Instant expiresAt,
            String metadataJson,
            Instant now
    ) {
        Long id = linkRepository.nextId();
        if (id == null) {
            throw new IllegalStateException("Unable to allocate new link ID");
        }

        boolean custom = StringUtils.hasText(req.customAlias());
        String code = custom ? aliasValidator.validateOrThrow(req.customAlias()) : codeGenerator.fromId(id);

        Link link = new Link();
        link.setId(id);
        link.setCode(code);
        link.setLongUrl(longUrl);
        link.setCreatedAt(now);
        link.setCreatedBy(createdBy);
        link.setExpiresAt(expiresAt);
        link.setDisabledAt(null);
        link.setRedirectStatus(redirectStatus);
        link.setCustom(custom);
        link.setMetadataJson(metadataJson);

        try {
            link = linkRepository.saveAndFlush(link);
        } catch (DataIntegrityViolationException ex) {
            if (custom) {
                throw new ConflictException("customAlias is already taken");
            }
            throw ex;
        }

        LinkStats stats = new LinkStats();
        stats.setLinkId(link.getId());
        stats.setClicksTotal(0L);
        stats.setLastClickedAt(null);
        linkStatsRepository.save(stats);

        cacheService.put(link, properties.getCacheTtl(), now);
        return link;
    }

    private int validateRedirectStatus(Integer redirectStatus) {
        int resolved = redirectStatus == null ? 302 : redirectStatus;
        if (!ALLOWED_REDIRECT_STATUSES.contains(resolved)) {
            throw new BadRequestException("redirectStatus must be one of 301,302,307,308");
        }
        return resolved;
    }

    private Instant validateExpiration(Instant expiresAt, Instant now) {
        if (expiresAt == null) {
            return null;
        }
        if (!expiresAt.isAfter(now)) {
            throw new BadRequestException("expiresAt must be in the future");
        }
        return expiresAt;
    }

    private boolean isInactive(Link link, Instant now) {
        return link.getDisabledAt() != null || (link.getExpiresAt() != null && !link.getExpiresAt().isAfter(now));
    }

    private String hashRequest(String longUrl, String customAlias, Instant expiresAt, int redirectStatus, String metadataJson) {
        String payload = String.join("|",
                longUrl == null ? "" : longUrl,
                customAlias == null ? "" : customAlias,
                expiresAt == null ? "" : expiresAt.toString(),
                Integer.toString(redirectStatus),
                metadataJson == null ? "" : metadataJson
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Could not hash idempotency payload", ex);
        }
    }

    private String writeMetadata(Map<String, Object> metadata) {
        if (metadata == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception ex) {
            throw new BadRequestException("metadata must be valid JSON");
        }
    }

    private Map<String, Object> readMetadata(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, MAP_TYPE);
        } catch (Exception ex) {
            return null;
        }
    }

    private String buildShortUrl(String code) {
        String base = properties.getBaseUrl();
        if (base.endsWith("/")) {
            return base + code;
        }
        return base + "/" + code;
    }
}
