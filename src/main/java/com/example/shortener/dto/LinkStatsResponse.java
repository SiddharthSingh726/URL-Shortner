package com.example.shortener.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record LinkStatsResponse(
        String code,
        long clicksTotal,
        Instant lastClickedAt,
        List<DailyCount> byDay
) {

    public record DailyCount(LocalDate date, long clicks) {
    }
}
