package com.example.shortener.controller;

import com.example.shortener.dto.CreateLinkRequest;
import com.example.shortener.dto.LinkResponse;
import com.example.shortener.dto.LinkStatsResponse;
import com.example.shortener.dto.UpdateLinkRequest;
import com.example.shortener.model.Link;
import com.example.shortener.service.LinkService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/links")
public class LinkController {

    private final LinkService linkService;

    public LinkController(LinkService linkService) {
        this.linkService = linkService;
    }

    @PostMapping
    public ResponseEntity<LinkResponse> create(
            @Valid @RequestBody CreateLinkRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            Authentication authentication
    ) {
        String createdBy = authentication == null ? "anonymous" : authentication.getName();
        Link created = linkService.create(request, createdBy, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(linkService.toResponse(created));
    }

    @GetMapping("/{code}")
    public LinkResponse get(@PathVariable String code) {
        return linkService.toResponse(linkService.getByCode(code));
    }

    @PatchMapping("/{code}")
    public LinkResponse update(@PathVariable String code, @RequestBody UpdateLinkRequest request) {
        return linkService.toResponse(linkService.update(code, request));
    }

    @GetMapping("/{code}/stats")
    public LinkStatsResponse stats(@PathVariable String code) {
        return linkService.getStats(code);
    }
}
