package com.portfolio.payshield.messaging;

import com.portfolio.payshield.domain.RiskDecisionEvent;
import com.portfolio.payshield.domain.RiskPolicy;
import com.portfolio.payshield.domain.TransferBookedEvent;
import java.time.Clock;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Produced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Configuration
class RiskTopology {
    private final ObjectMapper objectMapper;
    private final Clock clock;

    RiskTopology(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Bean
    org.apache.kafka.streams.kstream.KStream<String, String> riskStream(StreamsBuilder builder) {
        var decisions = builder.stream(
                        KafkaTopics.TRANSFERS,
                        Consumed.with(Serdes.String(), Serdes.String()))
                .mapValues(this::evaluate);
        decisions.to(
                KafkaTopics.RISK_DECISIONS,
                Produced.with(Serdes.String(), Serdes.String()));
        return decisions;
    }

    private String evaluate(String payload) {
        try {
            TransferBookedEvent transfer = objectMapper.readValue(payload, TransferBookedEvent.class);
            RiskPolicy.Decision decision = RiskPolicy.evaluate(transfer);
            var event = new RiskDecisionEvent(
                    UUID.nameUUIDFromBytes(
                            ("risk:" + transfer.eventId()).getBytes(StandardCharsets.UTF_8)),
                    transfer.transferId(),
                    decision.value(),
                    decision.reason(),
                    clock.instant());
            return objectMapper.writeValueAsString(event);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("invalid transfer event", exception);
        }
    }
}
