package com.portfolio.payshield.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntryJpaEntity {
    @Id public UUID id;

    @Column(name = "transfer_id", nullable = false)
    public UUID transferId;

    @Column(name = "account_id", nullable = false)
    public UUID accountId;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal amount;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public LedgerEntryJpaEntity() {}
}
