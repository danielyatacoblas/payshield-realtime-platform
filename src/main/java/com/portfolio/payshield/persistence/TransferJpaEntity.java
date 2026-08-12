package com.portfolio.payshield.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers")
public class TransferJpaEntity {
    @Id public UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
    public String idempotencyKey;

    @Column(name = "source_account_id", nullable = false)
    public UUID sourceAccountId;

    @Column(name = "destination_account_id", nullable = false)
    public UUID destinationAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal amount;

    @Column(nullable = false, length = 30)
    public String status;

    @Column(name = "risk_reason", length = 120)
    public String riskReason;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public TransferJpaEntity() {}
}
