package com.portfolio.payshield.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
class KafkaTopics {
    static final String TRANSFERS = "payshield.transfers.v1";
    static final String RISK_DECISIONS = "payshield.risk-decisions.v1";

    @Bean
    NewTopic transfersTopic() {
        return TopicBuilder.name(TRANSFERS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic riskDecisionsTopic() {
        return TopicBuilder.name(RISK_DECISIONS).partitions(3).replicas(1).build();
    }
}
