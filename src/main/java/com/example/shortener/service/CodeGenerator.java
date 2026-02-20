package com.example.shortener.service;

import org.springframework.stereotype.Component;

@Component
public class CodeGenerator {

    public String fromId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        return Base62.encode(id);
    }
}
