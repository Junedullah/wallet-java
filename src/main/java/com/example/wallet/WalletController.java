package com.example.wallet;

import java.net.URI;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WalletController {
    private final WalletService wallet;

    WalletController(WalletService wallet) {
        this.wallet = wallet;
    }

    @PostMapping("/accounts")
    ResponseEntity<AccountBalance> createAccount() {
        UUID id = wallet.createAccount();
        return ResponseEntity.created(URI.create("/accounts/" + id)).body(new AccountBalance(id, 0));
    }

    @GetMapping("/accounts/{id}")
    AccountBalance balance(@PathVariable UUID id) {
        return new AccountBalance(id, wallet.balance(id));
    }

    @PostMapping("/accounts/{id}/deposits")
    AccountBalance deposit(@PathVariable UUID id, @Valid @RequestBody Deposit request) {
        return new AccountBalance(id, wallet.deposit(id, request.amountPaise()));
    }

    @PostMapping("/transfers")
    ResponseEntity<Void> transfer(@Valid @RequestBody Transfer request) {
        wallet.transfer(request.fromAccountId(), request.toAccountId(), request.amountPaise());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(WalletException.class)
    ProblemDetail handleWalletError(WalletException exception) {
        HttpStatus status = switch (exception.reason()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case ACCOUNT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INSUFFICIENT_FUNDS, BALANCE_LIMIT_EXCEEDED -> HttpStatus.CONFLICT;
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setProperty("code", exception.reason().name());
        return problem;
    }

    record AccountBalance(UUID accountId, long balancePaise) {}

    record Deposit(@NotNull @Positive Long amountPaise) {}

    record Transfer(@NotNull UUID fromAccountId, @NotNull UUID toAccountId,
                    @NotNull @Positive Long amountPaise) {}
}
