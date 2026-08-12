package com.portfolio.payshield.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_risk_events")
public class ProcessedRiskEventJpaEntity {
    @Id public UUID id;

    @Column(name = "processed_at", nullable = false)
    public Instant processedAt;

    public ProcessedRiskEventJpaEntity() {}
}
