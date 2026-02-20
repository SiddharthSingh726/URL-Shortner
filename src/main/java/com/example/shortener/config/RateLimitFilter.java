package com.example.shortener.config;

import com.example.shortener.service.RateLimitService;
import com.example.shortener.service.RateLimitService.RateLimitDecision;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String REDIRECT_CODE_REGEX = "^/[A-Za-z0-9][A-Za-z0-9_-]{0,31}$";

    private final RateLimitService rateLimitService;
    private final ShortenerProperties properties;

    public RateLimitFilter(RateLimitService rateLimitService, ShortenerProperties properties) {
        this.rateLimitService = rateLimitService;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (path.startsWith("/actuator/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucket;
        int limit;
        if ("POST".equalsIgnoreCase(method) && "/api/v1/links".equals(path)) {
            bucket = "create";
            limit = properties.getCreateRateLimit();
        } else if ("GET".equalsIgnoreCase(method) && path.matches(REDIRECT_CODE_REGEX)) {
            bucket = "redirect";
            limit = properties.getRedirectRateLimit();
        } else {
            filterChain.doFilter(request, response);
            return;
        }

        String clientId = clientId(request);
        RateLimitDecision decision = rateLimitService.consume(bucket, clientId, limit, properties.getRateWindow());
        if (!decision.allowed()) {
            response.setStatus(429);
            response.setHeader("Retry-After", Long.toString(decision.retryAfterSeconds()));
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too Many Requests\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String clientId(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            int comma = forwardedFor.indexOf(',');
            return comma > 0 ? forwardedFor.substring(0, comma).trim() : forwardedFor.trim();
        }
        return request.getRemoteAddr();
    }
}
