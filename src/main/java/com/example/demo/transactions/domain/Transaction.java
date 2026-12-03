package com.example.demo.transactions.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record Transaction(
        String publicId,
        Instant timestamp,
        BigDecimal amount,
        String currency,
        Type type,
        String description,
        Status status,
        String maskedAccount) {

    public Transaction {
        if (publicId == null || publicId.isBlank()) {
            throw new IllegalArgumentException("publicId must not be blank");
        }
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("currency must be an uppercase three-letter code");
        }
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(description, "description must not be null");
        Objects.requireNonNull(status, "status must not be null");
        if (maskedAccount == null || !maskedAccount.matches("[*xX•●]+[0-9]{0,4}")) {
            throw new IllegalArgumentException("maskedAccount must contain only a mask and up to four digits");
        }
    }

    public enum Type {
        DEBIT,
        CREDIT
    }

    public enum Status {
        PENDING,
        COMPLETED,
        REJECTED
    }
}
