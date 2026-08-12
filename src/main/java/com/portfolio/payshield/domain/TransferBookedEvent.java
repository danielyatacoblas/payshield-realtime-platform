package com.portfolio.payshield.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferBookedEvent(
        UUID eventId,
        UUID transferId,
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        Instant occurredAt) {}
