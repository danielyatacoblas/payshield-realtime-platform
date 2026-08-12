package com.portfolio.payshield.domain;

import java.time.Instant;
import java.util.UUID;

public record RiskDecisionEvent(
        UUID eventId,
        UUID transferId,
        String decision,
        String reason,
        Instant occurredAt) {}
