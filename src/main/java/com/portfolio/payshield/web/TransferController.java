package com.portfolio.payshield.web;

import com.portfolio.payshield.application.TransferApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class TransferController {
    private final TransferApplicationService service;

    public TransferController(TransferApplicationService service) {
        this.service = service;
    }

    @PutMapping("/accounts/{accountId}")
    TransferApplicationService.AccountView setBalance(
            @PathVariable UUID accountId, @Valid @RequestBody SetBalanceRequest request) {
        return service.setBalance(accountId, request.balance());
    }

    @GetMapping("/accounts/{accountId}")
    TransferApplicationService.AccountView findAccount(@PathVariable UUID accountId) {
        return service.findAccount(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "account not found"));
    }

    @PostMapping("/transfers")
    ResponseEntity<TransferApplicationService.TransferView> create(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody CreateTransferRequest request) {
        var result = service.createTransfer(
                idempotencyKey,
                request.sourceAccountId(),
                request.destinationAccountId(),
                request.amount());
        if (result.created()) {
            return ResponseEntity.created(URI.create("/api/v1/transfers/" + result.transfer().id()))
                    .body(result.transfer());
        }
        return ResponseEntity.ok(result.transfer());
    }

    @GetMapping("/transfers/{transferId}")
    TransferApplicationService.TransferView findTransfer(@PathVariable UUID transferId) {
        return service.findTransfer(transferId)
                .orElseThrow(() -> new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "transfer not found"));
    }

    record SetBalanceRequest(@NotNull @DecimalMin("0.00") BigDecimal balance) {}

    record CreateTransferRequest(
            @NotNull UUID sourceAccountId,
            @NotNull UUID destinationAccountId,
            @NotNull @DecimalMin("0.01") BigDecimal amount) {}
}
