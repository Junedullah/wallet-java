package com.example.wallet;

final class WalletException extends RuntimeException {
    enum Reason {
        ACCOUNT_NOT_FOUND, INVALID_REQUEST, INSUFFICIENT_FUNDS, BALANCE_LIMIT_EXCEEDED
    }

    private final Reason reason;

    WalletException(Reason reason, String detail) {
        super(detail);
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
