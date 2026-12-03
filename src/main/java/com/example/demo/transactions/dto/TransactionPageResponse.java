package com.example.demo.transactions.dto;

import java.util.List;

public record TransactionPageResponse(
        List<TransactionResponse> transactions,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public TransactionPageResponse {
        transactions = List.copyOf(transactions);
    }
}
