package com.example.demo.transactions.service;

import com.example.demo.transactions.domain.Transaction;
import com.example.demo.transactions.dto.TransactionPageResponse;
import com.example.demo.transactions.dto.TransactionResponse;
import com.example.demo.transactions.repository.InMemoryTransactionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionHistoryService {

    private final InMemoryTransactionRepository repository;

    public TransactionHistoryService(InMemoryTransactionRepository repository) {
        this.repository = repository;
    }

    public TransactionPageResponse getPage(String userId, int page, int size) {
        List<Transaction> history = repository.findByUserId(userId);
        long offset = (long) page * size;
        List<TransactionResponse> transactions;

        if (offset >= history.size()) {
            transactions = List.of();
        } else {
            int start = (int) offset;
            int end = (int) Math.min(offset + size, history.size());
            transactions = history.subList(start, end).stream()
                    .map(TransactionResponse::from)
                    .toList();
        }

        long totalElements = history.size();
        int totalPages = totalElements == 0
                ? 0
                : Math.toIntExact((totalElements + size - 1L) / size);
        return new TransactionPageResponse(transactions, page, size, totalElements, totalPages);
    }
}
