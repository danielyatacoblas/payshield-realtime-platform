package com.portfolio.payshield.messaging;

import com.portfolio.payshield.persistence.OutboxEventJpaEntity;
import com.portfolio.payshield.persistence.OutboxEventRepository;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "payshield.outbox.enabled", havingValue = "true", matchIfMissing = true)
class OutboxRelay {
    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Clock clock;

    OutboxRelay(
            OutboxEventRepository repository,
            KafkaTemplate<String, String> kafkaTemplate,
            Clock clock) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${payshield.outbox.interval-ms:500}")
    void publish() {
        for (OutboxEventJpaEntity event : repository.findTop50ByPublishedAtIsNullOrderByOccurredAtAsc()) {
            try {
                kafkaTemplate
                        .send(KafkaTopics.TRANSFERS, event.aggregateId.toString(), event.payload)
                        .get(10, TimeUnit.SECONDS);
                event.publishedAt = clock.instant();
                repository.save(event);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException exception) {
                throw new IllegalStateException("could not publish transfer", exception);
            }
        }
    }

}
