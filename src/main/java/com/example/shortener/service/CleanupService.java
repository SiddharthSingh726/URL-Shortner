package com.example.shortener.service;

import com.example.shortener.repository.LinkRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CleanupService {

    private final LinkRepository linkRepository;
    private final Clock clock;

    public CleanupService(LinkRepository linkRepository, Clock clock) {
        this.linkRepository = linkRepository;
        this.clock = clock;
    }

    @Scheduled(cron = "${shortener.cleanup-cron:0 0 * * * *}")
    @Transactional
    public void purgeExpiredLinks() {
        Instant now = Instant.now(clock);
        linkRepository.deleteExpiredBefore(now);
    }
}
