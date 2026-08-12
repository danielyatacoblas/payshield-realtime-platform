package com.portfolio.payshield.application;

import com.portfolio.payshield.domain.RiskDecisionEvent;
import com.portfolio.payshield.domain.TransferBookedEvent;
import com.portfolio.payshield.persistence.AccountJpaEntity;
import com.portfolio.payshield.persistence.AccountRepository;
import com.portfolio.payshield.persistence.LedgerEntryJpaEntity;
import com.portfolio.payshield.persistence.LedgerEntryRepository;
import com.portfolio.payshield.persistence.OutboxEventJpaEntity;
import com.portfolio.payshield.persistence.OutboxEventRepository;
import com.portfolio.payshield.persistence.ProcessedRiskEventJpaEntity;
import com.portfolio.payshield.persistence.ProcessedRiskEventRepository;
import com.portfolio.payshield.persistence.TransferJpaEntity;
import com.portfolio.payshield.persistence.TransferRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class TransferApplicationService {
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerEntryRepository ledger;
    private final OutboxEventRepository outbox;
    private final ProcessedRiskEventRepository processedRisks;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public TransferApplicationService(
            AccountRepository accounts,
            TransferRepository transfers,
            LedgerEntryRepository ledger,
            OutboxEventRepository outbox,
            ProcessedRiskEventRepository processedRisks,
            ObjectMapper objectMapper,
            Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.outbox = outbox;
        this.processedRisks = processedRisks;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public AccountView setBalance(UUID accountId, BigDecimal balance) {
        BigDecimal normalized = money(balance);
        if (normalized.signum() < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        AccountJpaEntity entity = accounts.findById(accountId).orElseGet(AccountJpaEntity::new);
        entity.id = accountId;
        entity.balance = normalized;
        return toView(accounts.save(entity));
    }

    @Transactional(readOnly = true)
    public Optional<AccountView> findAccount(UUID accountId) {
        return accounts.findById(accountId).map(TransferApplicationService::toView);
    }

    @Transactional
    public CreateResult createTransfer(
            String idempotencyKey, UUID sourceId, UUID destinationId, BigDecimal requestedAmount) {
        Optional<TransferJpaEntity> existing = transfers.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new CreateResult(toView(existing.orElseThrow()), false);
        }
        if (sourceId.equals(destinationId)) {
            throw new IllegalArgumentException("source and destination must differ");
        }
        BigDecimal amount = money(requestedAmount);
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        List<AccountJpaEntity> locked = accounts.lockAllOrdered(List.of(sourceId, destinationId));
        if (locked.size() != 2) {
            throw new IllegalArgumentException("both accounts must exist");
        }
        AccountJpaEntity source = locked.stream()
                .filter(account -> account.id.equals(sourceId))
                .findFirst()
                .orElseThrow();
        AccountJpaEntity destination = locked.stream()
                .filter(account -> account.id.equals(destinationId))
                .findFirst()
                .orElseThrow();
        if (source.balance.compareTo(amount) < 0) {
            throw new IllegalStateException("insufficient funds");
        }

        Instant now = clock.instant();
        UUID transferId = UUID.randomUUID();
        source.balance = source.balance.subtract(amount);
        destination.balance = destination.balance.add(amount);

        LedgerEntryJpaEntity debit = entry(transferId, sourceId, amount.negate(), now);
        LedgerEntryJpaEntity credit = entry(transferId, destinationId, amount, now);
        if (debit.amount.add(credit.amount).signum() != 0) {
            throw new IllegalStateException("double-entry invariant violated");
        }
        TransferJpaEntity transfer = new TransferJpaEntity();
        transfer.id = transferId;
        transfer.idempotencyKey = idempotencyKey;
        transfer.sourceAccountId = sourceId;
        transfer.destinationAccountId = destinationId;
        transfer.amount = amount;
        transfer.status = "PENDING_RISK";
        transfer.createdAt = now;
        transfers.save(transfer);
        ledger.saveAll(List.of(debit, credit));

        UUID eventId = UUID.randomUUID();
        var event = new TransferBookedEvent(
                eventId, transferId, sourceId, destinationId, amount, now);
        OutboxEventJpaEntity outboxEvent = new OutboxEventJpaEntity();
        outboxEvent.id = eventId;
        outboxEvent.aggregateId = transferId;
        outboxEvent.payload = serialize(event);
        outboxEvent.occurredAt = now;
        outbox.save(outboxEvent);
        return new CreateResult(toView(transfer), true);
    }

    @Transactional
    public void applyRiskDecision(RiskDecisionEvent event) {
        if (processedRisks.existsById(event.eventId())) {
            return;
        }
        TransferJpaEntity transfer = transfers.findById(event.transferId())
                .orElseThrow(() -> new IllegalStateException("transfer not found"));
        if ("PENDING_RISK".equals(transfer.status)) {
            transfer.status = "APPROVE".equals(event.decision()) ? "APPROVED" : "HELD";
            transfer.riskReason = event.reason();
        }
        ProcessedRiskEventJpaEntity processed = new ProcessedRiskEventJpaEntity();
        processed.id = event.eventId();
        processed.processedAt = clock.instant();
        processedRisks.save(processed);
    }

    @Transactional(readOnly = true)
    public Optional<TransferView> findTransfer(UUID transferId) {
        return transfers.findById(transferId).map(TransferApplicationService::toView);
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new IllegalStateException("could not serialize event", exception);
        }
    }

    private static LedgerEntryJpaEntity entry(
            UUID transferId, UUID accountId, BigDecimal amount, Instant createdAt) {
        LedgerEntryJpaEntity entry = new LedgerEntryJpaEntity();
        entry.id = UUID.randomUUID();
        entry.transferId = transferId;
        entry.accountId = accountId;
        entry.amount = amount;
        entry.createdAt = createdAt;
        return entry;
    }

    private static BigDecimal money(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("amount is required");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static AccountView toView(AccountJpaEntity entity) {
        return new AccountView(entity.id, entity.balance);
    }

    private static TransferView toView(TransferJpaEntity entity) {
        return new TransferView(
                entity.id,
                entity.sourceAccountId,
                entity.destinationAccountId,
                entity.amount,
                entity.status,
                entity.riskReason,
                entity.createdAt);
    }

    public record AccountView(UUID id, BigDecimal balance) {}

    public record TransferView(
            UUID id,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            String status,
            String riskReason,
            Instant createdAt) {}

    public record CreateResult(TransferView transfer, boolean created) {}
}
