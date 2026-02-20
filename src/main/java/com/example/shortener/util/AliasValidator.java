package com.example.shortener.util;

import com.example.shortener.config.ShortenerProperties;
import com.example.shortener.exception.BadRequestException;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class AliasValidator {

    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_-]{0,31}$");

    private final ShortenerProperties properties;

    public AliasValidator(ShortenerProperties properties) {
        this.properties = properties;
    }

    public String validateOrThrow(String alias) {
        if (alias == null || alias.isBlank()) {
            throw new BadRequestException("customAlias must not be blank");
        }

        String cleaned = alias.trim();
        if (!ALIAS_PATTERN.matcher(cleaned).matches()) {
            throw new BadRequestException("customAlias must match [A-Za-z0-9][A-Za-z0-9_-]{0,31}");
        }

        Set<String> reserved = properties.getReservedAliases();
        if (reserved != null && reserved.contains(cleaned.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("customAlias is reserved");
        }
        return cleaned;
    }
}
