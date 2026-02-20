package com.example.shortener.repository;

import com.example.shortener.model.LinkStats;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LinkStatsRepository extends JpaRepository<LinkStats, Long> {

    @Modifying
    @Query(value = """
            update link_stats
               set clicks_total = clicks_total + :delta,
                   last_clicked_at = case
                       when last_clicked_at is null or last_clicked_at < :lastClickedAt then :lastClickedAt
                       else last_clicked_at
                   end
             where link_id = :linkId
            """, nativeQuery = true)
    int addClicks(@Param("linkId") Long linkId, @Param("delta") long delta, @Param("lastClickedAt") Instant lastClickedAt);
}
