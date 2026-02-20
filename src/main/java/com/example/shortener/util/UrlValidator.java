package com.example.shortener.util;

import com.example.shortener.exception.BadRequestException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class UrlValidator {

    public String validateAndCanonicalize(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new BadRequestException("longUrl must not be blank");
        }

        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException ex) {
            throw new BadRequestException("longUrl is not a valid URI");
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new BadRequestException("Only http and https schemes are allowed");
        }

        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new BadRequestException("longUrl must contain a valid host");
        }

        if (uri.getRawUserInfo() != null) {
            throw new BadRequestException("URLs containing credentials are not allowed");
        }

        String canonicalHost = uri.getHost().toLowerCase(Locale.ROOT);
        String canonicalPath = uri.getRawPath() == null || uri.getRawPath().isBlank() ? "/" : uri.getRawPath();
        URI canonical;
        try {
            canonical = new URI(
                    scheme,
                    null,
                    canonicalHost,
                    uri.getPort(),
                    canonicalPath,
                    uri.getRawQuery(),
                    null
            );
        } catch (URISyntaxException ex) {
            throw new BadRequestException("longUrl cannot be canonicalized");
        }

        String finalUrl = canonical.toASCIIString();
        if (finalUrl.length() > 2048) {
            throw new BadRequestException("longUrl exceeds maximum length");
        }
        return finalUrl;
    }
}
