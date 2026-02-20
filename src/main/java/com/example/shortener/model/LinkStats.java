package com.example.shortener.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "link_stats")
public class LinkStats {

    @Id
    @Column(name = "link_id", nullable = false)
    private Long linkId;

    @Column(name = "clicks_total", nullable = false)
    private long clicksTotal;

    @Column(name = "last_clicked_at")
    private Instant lastClickedAt;

    public Long getLinkId() {
        return linkId;
    }

    public void setLinkId(Long linkId) {
        this.linkId = linkId;
    }

    public long getClicksTotal() {
        return clicksTotal;
    }

    public void setClicksTotal(long clicksTotal) {
        this.clicksTotal = clicksTotal;
    }

    public Instant getLastClickedAt() {
        return lastClickedAt;
    }

    public void setLastClickedAt(Instant lastClickedAt) {
        this.lastClickedAt = lastClickedAt;
    }
}
