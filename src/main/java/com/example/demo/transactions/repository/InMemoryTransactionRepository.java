package com.example.demo.transactions.repository;

import com.example.demo.transactions.domain.Transaction;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTransactionRepository {

    private static final Comparator<Transaction> TRANSACTION_ORDER =
            Comparator.comparing(Transaction::timestamp).reversed()
                    .thenComparing(Transaction::publicId);

    private final ConcurrentHashMap<String, List<Transaction>> transactionsByUser = new ConcurrentHashMap<>();
    private boolean initialized;

    public synchronized void initialize(Map<String, List<Transaction>> seedData) {
        if (initialized) {
            throw new IllegalStateException("Transaction seed data has already been initialized");
        }
        seedData.forEach((userId, transactions) ->
                transactionsByUser.put(userId, transactions.stream().sorted(TRANSACTION_ORDER).toList()));
        initialized = true;
    }

    public List<Transaction> findByUserId(String userId) {
        return transactionsByUser.getOrDefault(userId, List.of());
    }
}
