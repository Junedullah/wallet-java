package com.example.wallet;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
class WalletService {
    // All reads and writes use the same monitor, including both sides of a transfer.
    private final Map<UUID, Long> balances = new HashMap<>();

    synchronized UUID createAccount() {
        UUID id;
        do {
            id = UUID.randomUUID();
        } while (balances.putIfAbsent(id, 0L) != null);
        return id;
    }

    synchronized long balance(UUID id) {
        Long balance = balances.get(id);
        if (balance == null) {
            throw new WalletException(WalletException.Reason.ACCOUNT_NOT_FOUND, "Account " + id + " does not exist.");
        }
        return balance;
    }

    synchronized long deposit(UUID id, long amount) {
        requirePositiveAmount(amount);
        long updated = credit(balance(id), amount);
        balances.put(id, updated);
        return updated;
    }

    synchronized void transfer(UUID from, UUID to, long amount) {
        requirePositiveAmount(amount);
        if (from.equals(to)) {
            throw new WalletException(WalletException.Reason.INVALID_REQUEST, "Transfer accounts must be different.");
        }

        long sourceBalance = balance(from);
        long destinationBalance = balance(to);
        if (sourceBalance < amount) {
            throw new WalletException(WalletException.Reason.INSUFFICIENT_FUNDS, "The source account has insufficient funds.");
        }

        long creditedBalance = credit(destinationBalance, amount);
        balances.put(from, sourceBalance - amount);
        balances.put(to, creditedBalance);
    }

    private static long credit(long balance, long amount) {
        if (amount > Long.MAX_VALUE - balance) {
            throw new WalletException(WalletException.Reason.BALANCE_LIMIT_EXCEEDED, "The resulting balance would exceed the supported limit.");
        }
        return balance + amount;
    }

    private static void requirePositiveAmount(long amount) {
        if (amount <= 0) {
            throw new WalletException(WalletException.Reason.INVALID_REQUEST, "Amount must be positive.");
        }
    }
}
