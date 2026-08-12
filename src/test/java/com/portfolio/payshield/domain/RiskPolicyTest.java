package com.portfolio.payshield.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RiskPolicyTest {
    @Test
    void approvesOrdinaryTransfersAndReviewsLargeOnes() {
        UUID source = UUID.randomUUID();
        UUID destination = UUID.randomUUID();
        var ordinary = new TransferBookedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                source,
                destination,
                new BigDecimal("100.00"),
                Instant.EPOCH);
        var large = new TransferBookedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                source,
                destination,
                new BigDecimal("5000.00"),
                Instant.EPOCH);

        assertThat(RiskPolicy.evaluate(ordinary).value()).isEqualTo("APPROVE");
        assertThat(RiskPolicy.evaluate(large).value()).isEqualTo("REVIEW");
    }
}
