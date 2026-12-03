package com.example.demo.transactions.dto;

import com.example.demo.transactions.domain.Transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String publicId,
        Instant timestamp,
        BigDecimal amount,
        String currency,
        Transaction.Type type,
        String description,
        Transaction.Status status,
        String maskedAccount) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.publicId(),
                transaction.timestamp(),
                transaction.amount(),
                transaction.currency(),
                transaction.type(),
                transaction.description(),
                transaction.status(),
                transaction.maskedAccount());
    }
}
