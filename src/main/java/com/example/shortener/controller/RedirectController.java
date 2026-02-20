package com.example.shortener.controller;

import com.example.shortener.service.RedirectService;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedirectController {

    private final RedirectService redirectService;

    public RedirectController(RedirectService redirectService) {
        this.redirectService = redirectService;
    }

    @GetMapping("/{code:[A-Za-z0-9][A-Za-z0-9_-]{0,31}}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        RedirectService.RedirectResolution resolution = redirectService.resolve(code);
        return ResponseEntity.status(resolution.redirectStatus())
                .location(URI.create(resolution.longUrl()))
                .build();
    }
}
