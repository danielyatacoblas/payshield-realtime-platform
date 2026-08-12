package com.portfolio.payshield.messaging;

import com.portfolio.payshield.application.TransferApplicationService;
import com.portfolio.payshield.domain.RiskDecisionEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
class RiskDecisionConsumer {
    private final ObjectMapper objectMapper;
    private final TransferApplicationService service;

    RiskDecisionConsumer(ObjectMapper objectMapper, TransferApplicationService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = KafkaTopics.RISK_DECISIONS, groupId = "payshield-ledger-v1")
    void consume(String payload) throws JacksonException {
        service.applyRiskDecision(objectMapper.readValue(payload, RiskDecisionEvent.class));
    }
}
