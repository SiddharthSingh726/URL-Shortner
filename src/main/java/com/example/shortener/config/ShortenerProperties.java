package com.example.shortener.config;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shortener")
public class ShortenerProperties {

    private String baseUrl = "http://localhost:8080";
    private Duration cacheTtl = Duration.ofMinutes(10);
    private Duration rateWindow = Duration.ofMinutes(1);
    private int createRateLimit = 30;
    private int redirectRateLimit = 300;
    private Duration analyticsFlushInterval = Duration.ofSeconds(30);
    private Set<String> reservedAliases = new HashSet<>(Set.of(
            "api", "actuator", "health", "metrics", "prometheus", "favicon.ico"
    ));
    private List<String> apiKeys = List.of("dev-api-key");

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public Duration getCacheTtl() {
        return cacheTtl;
    }

    public void setCacheTtl(Duration cacheTtl) {
        this.cacheTtl = cacheTtl;
    }

    public Duration getRateWindow() {
        return rateWindow;
    }

    public void setRateWindow(Duration rateWindow) {
        this.rateWindow = rateWindow;
    }

    public int getCreateRateLimit() {
        return createRateLimit;
    }

    public void setCreateRateLimit(int createRateLimit) {
        this.createRateLimit = createRateLimit;
    }

    public int getRedirectRateLimit() {
        return redirectRateLimit;
    }

    public void setRedirectRateLimit(int redirectRateLimit) {
        this.redirectRateLimit = redirectRateLimit;
    }

    public Duration getAnalyticsFlushInterval() {
        return analyticsFlushInterval;
    }

    public void setAnalyticsFlushInterval(Duration analyticsFlushInterval) {
        this.analyticsFlushInterval = analyticsFlushInterval;
    }

    public Set<String> getReservedAliases() {
        return reservedAliases;
    }

    public void setReservedAliases(Set<String> reservedAliases) {
        this.reservedAliases = reservedAliases;
    }

    public List<String> getApiKeys() {
        return apiKeys;
    }

    public void setApiKeys(List<String> apiKeys) {
        this.apiKeys = apiKeys;
    }
}
