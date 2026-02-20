package com.example.shortener.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.shortener.config.ShortenerProperties;
import com.example.shortener.exception.BadRequestException;
import org.junit.jupiter.api.Test;

class AliasValidatorTest {

    private final AliasValidator validator = new AliasValidator(new ShortenerProperties());

    @Test
    void acceptsValidAlias() {
        assertEquals("my-campaign_2026", validator.validateOrThrow("my-campaign_2026"));
    }

    @Test
    void rejectsReservedAlias() {
        assertThrows(BadRequestException.class, () -> validator.validateOrThrow("api"));
    }

    @Test
    void rejectsInvalidCharacters() {
        assertThrows(BadRequestException.class, () -> validator.validateOrThrow("bad alias"));
    }
}
