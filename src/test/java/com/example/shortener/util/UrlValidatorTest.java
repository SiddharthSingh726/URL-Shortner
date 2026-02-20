package com.example.shortener.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.shortener.exception.BadRequestException;
import org.junit.jupiter.api.Test;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator();

    @Test
    void validatesAndCanonicalizes() {
        String out = validator.validateAndCanonicalize("HTTPS://Example.COM/path?q=1#fragment");
        assertEquals("https://example.com/path?q=1", out);
    }

    @Test
    void rejectsInvalidScheme() {
        assertThrows(BadRequestException.class, () -> validator.validateAndCanonicalize("ftp://example.com/file"));
    }

    @Test
    void rejectsMalformedInput() {
        assertThrows(BadRequestException.class, () -> validator.validateAndCanonicalize("not-a-url"));
    }
}
