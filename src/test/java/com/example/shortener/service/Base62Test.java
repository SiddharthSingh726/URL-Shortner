package com.example.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Base62Test {

    @Test
    void encodeZero() {
        assertEquals("0", Base62.encode(0));
    }

    @Test
    void encodeKnownValues() {
        assertEquals("1", Base62.encode(1));
        assertEquals("z", Base62.encode(61));
        assertEquals("10", Base62.encode(62));
    }

    @Test
    void encodeRejectsNegative() {
        assertThrows(IllegalArgumentException.class, () -> Base62.encode(-1));
    }
}
