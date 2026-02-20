package com.example.shortener.service;

public final class Base62 {

    private static final char[] ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();
    private static final int BASE = ALPHABET.length;

    private Base62() {
    }

    public static String encode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("value must be non-negative");
        }
        if (value == 0) {
            return "0";
        }

        long current = value;
        StringBuilder sb = new StringBuilder();
        while (current > 0) {
            int remainder = (int) (current % BASE);
            sb.append(ALPHABET[remainder]);
            current = current / BASE;
        }
        return sb.reverse().toString();
    }
}
