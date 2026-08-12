package com.portfolio.payshield.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class AccountJpaEntity {
    @Id public UUID id;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal balance;

    @Version public long version;

    public AccountJpaEntity() {}
}
