package com.portfolio.payshield;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.payshield.application.TransferApplicationService;
import com.portfolio.payshield.persistence.LedgerEntryRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {
    "spring.kafka.streams.auto-startup=false",
    "spring.kafka.listener.auto-startup=false",
    "payshield.outbox.enabled=false"
})
@Testcontainers(disabledWithoutDocker = true)
class TransferPersistenceIntegrationTest {
    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired TransferApplicationService service;
    @Autowired LedgerEntryRepository ledger;

    @Test
    void persistsExactlyTwoBalancedEntriesAndHonorsIdempotency() {
        UUID source = UUID.randomUUID();
        UUID destination = UUID.randomUUID();
        service.setBalance(source, new BigDecimal("100.00"));
        service.setBalance(destination, BigDecimal.ZERO);

        var first = service.createTransfer("integration-1", source, destination, new BigDecimal("25.00"));
        var retry = service.createTransfer("integration-1", source, destination, new BigDecimal("25.00"));
        var entries = ledger.findByTransferId(first.transfer().id());

        assertThat(first.created()).isTrue();
        assertThat(retry.created()).isFalse();
        assertThat(entries).hasSize(2);
        assertThat(entries.stream().map(entry -> entry.amount).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(service.findAccount(source).orElseThrow().balance())
                .isEqualByComparingTo("75.00");
        assertThat(service.findAccount(destination).orElseThrow().balance())
                .isEqualByComparingTo("25.00");
    }
}
