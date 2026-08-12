package com.portfolio.payshield.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedRiskEventRepository
        extends JpaRepository<ProcessedRiskEventJpaEntity, UUID> {}
