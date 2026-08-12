package com.portfolio.payshield.domain;

import java.math.BigDecimal;

public final class RiskPolicy {
    public static final BigDecimal REVIEW_THRESHOLD = new BigDecimal("5000.00");

    private RiskPolicy() {}

    public static Decision evaluate(TransferBookedEvent event) {
        if (event.amount().compareTo(REVIEW_THRESHOLD) >= 0) {
            return new Decision("REVIEW", "AMOUNT_THRESHOLD");
        }
        if (event.sourceAccountId().equals(event.destinationAccountId())) {
            return new Decision("REVIEW", "SAME_ACCOUNT");
        }
        return new Decision("APPROVE", "RULES_PASSED");
    }

    public record Decision(String value, String reason) {}
}
